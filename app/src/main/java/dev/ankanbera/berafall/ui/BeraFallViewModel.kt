package dev.ankanbera.berafall.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.ankanbera.berafall.BeraFallApp
import dev.ankanbera.berafall.accessibility.BeraFallAccessibilityService
import dev.ankanbera.berafall.core.model.AssistantMode
import dev.ankanbera.berafall.core.model.SttEngineChoice
import dev.ankanbera.berafall.core.model.UserSettings
import dev.ankanbera.berafall.data.models.DownloadState
import dev.ankanbera.berafall.data.models.ModelCatalog
import dev.ankanbera.berafall.data.models.ModelFileSpec
import dev.ankanbera.berafall.engine.voice.WakeWordForegroundService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BeraFallViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BeraFallApp
    private val container = app.container

    val settings: StateFlow<UserSettings> = container.settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserSettings()
        )

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _readyModes = MutableStateFlow<Set<AssistantMode>>(emptySet())
    val readyModes: StateFlow<Set<AssistantMode>> = _readyModes.asStateFlow()

    private val _availableBytes = MutableStateFlow(0L)
    val availableBytes: StateFlow<Long> = _availableBytes.asStateFlow()

    private val _usedModelBytes = MutableStateFlow(0L)
    val usedModelBytes: StateFlow<Long> = _usedModelBytes.asStateFlow()

    private var downloadJob: Job? = null

    init {
        refreshStorageInfo()
    }

    fun refreshStorageInfo() {
        _availableBytes.value = container.modelStorageManager.availableBytes()
        _usedModelBytes.value = container.modelStorageManager.totalUsedBytes()
        _readyModes.value = ModelCatalog.entries
            .filter { (_, spec) -> container.modelStorageManager.isModeReady(spec) }
            .keys
    }

    fun selectLanguage(tag: String) {
        viewModelScope.launch { container.settingsRepository.setLanguage(tag) }
    }

    fun selectMode(mode: AssistantMode) {
        viewModelScope.launch { container.settingsRepository.setMode(mode) }
    }

    fun selectSttEngine(choice: SttEngineChoice) {
        viewModelScope.launch { container.settingsRepository.setSttEngine(choice) }
    }

    fun updateWakeWord(enabled: Boolean, phrase: String) {
        val clean = phrase.trim().ifEmpty { "BeraFall" }
        viewModelScope.launch {
            container.settingsRepository.setWakeWord(enabled, clean)
            if (enabled) {
                WakeWordForegroundService.start(app, clean)
            } else {
                WakeWordForegroundService.stop(app)
            }
        }
    }

    fun updateWakePhraseOnly(phrase: String) {
        viewModelScope.launch {
            val currentEnabled = settings.value.wakeWordEnabled
            val clean = phrase.trim().ifEmpty { "BeraFall" }
            container.settingsRepository.setWakeWord(currentEnabled, clean)
            if (currentEnabled) {
                WakeWordForegroundService.updatePhrase(app, clean)
            }
        }
    }

    fun setBatterySaver(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setBatterySaver(enabled) }
    }

    fun addBlockedPackage(pkg: String) {
        val clean = pkg.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val next = settings.value.customBlockedPackages + clean
            container.settingsRepository.setCustomBlockedPackages(next)
        }
    }

    fun removeBlockedPackage(pkg: String) {
        viewModelScope.launch {
            val next = settings.value.customBlockedPackages - pkg
            container.settingsRepository.setCustomBlockedPackages(next)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { container.settingsRepository.setOnboardingCompleted(true) }
    }

    fun startDownload(mode: AssistantMode) {
        val spec = ModelCatalog.entries[mode] ?: return
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            container.resumableDownloader.downloadModePackage(spec).collect { state ->
                _downloadState.value = state
                if (state is DownloadState.Completed) {
                    refreshStorageInfo()
                    _statusBanner.value = "${mode.title} প্রস্তুত!"
                }
            }
        }
    }

    fun pauseDownload() {
        container.resumableDownloader.pause()
    }

    fun cancelDownload() {
        container.resumableDownloader.cancel()
        _downloadState.value = DownloadState.Idle
    }

    fun importModelFileFromSaf(mode: AssistantMode, uri: Uri, isMmproj: Boolean = false) {
        val spec = ModelCatalog.entries[mode] ?: return
        val target: ModelFileSpec = if (isMmproj) {
            spec.mmproj ?: run {
                _statusBanner.value = "${mode.title}-এ mmproj ফাইল লাগে না।"
                return
            }
        } else {
            spec.mainModel
        }
        viewModelScope.launch {
            _downloadState.value = DownloadState.Downloading(target.fileName, 0L, target.approxBytes)
            val result = container.modelStorageManager.importFromSafUri(uri, target) { copied, total ->
                _downloadState.value = DownloadState.Downloading(target.fileName, copied, total)
            }
            result.onSuccess {
                refreshStorageInfo()
                _downloadState.value = DownloadState.Idle
                _statusBanner.value = "${target.fileName} ইমপোর্ট সম্পন্ন!"
            }.onFailure { err ->
                _downloadState.value = DownloadState.Failed(err.message ?: "SAF ইমপোর্ট ব্যর্থ")
            }
        }
    }

    fun loadSelectedMode() {
        val mode = settings.value.selectedMode
        val spec = ModelCatalog.entries[mode] ?: return
        if (!container.modelStorageManager.isModeReady(spec)) {
            _statusBanner.value = "${mode.title}-এর মডেল ফাইল এখনো পাওয়া যায়নি।"
            return
        }
        viewModelScope.launch {
            val res = container.llmEngine.load(
                mode = mode,
                modelPath = container.modelStorageManager.modelFile(spec.mainModel).absolutePath,
                mmprojPath = spec.mmproj?.let { container.modelStorageManager.modelFile(it).absolutePath }
            )
            _statusBanner.value = res.fold(
                onSuccess = { "${mode.title} লোড হয়েছে!" },
                onFailure = { it.message ?: "মডেল লোড ব্যর্থ" }
            )
        }
    }

    fun deleteModeModels(mode: AssistantMode) {
        val spec = ModelCatalog.entries[mode] ?: return
        container.modelStorageManager.deleteModeFiles(spec)
        if (container.llmEngine.loadedMode == mode) container.llmEngine.unload()
        refreshStorageInfo()
        _statusBanner.value = "${mode.title}-এর মডেল মুছে ফেলা হয়েছে।"
    }

    fun triggerOverlayDemo() {
        val service = BeraFallAccessibilityService.instance
        if (service == null) {
            _statusBanner.value = "আগে Accessibility Service চালু করুন।"
            return
        }
        service.showDemoOverlay()
    }

    fun triggerListening() {
        val service = BeraFallAccessibilityService.instance
        if (service == null) {
            _statusBanner.value = "আগে Accessibility Service চালু করুন।"
            return
        }
        service.startVoiceCommand()
    }

    fun clearBanner() {
        _statusBanner.value = null
    }
}
