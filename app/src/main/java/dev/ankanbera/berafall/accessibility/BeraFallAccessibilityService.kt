package dev.ankanbera.berafall.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import dev.ankanbera.berafall.BeraFallApp
import dev.ankanbera.berafall.core.model.ConfirmRequest
import dev.ankanbera.berafall.core.model.ScreenSnapshot
import dev.ankanbera.berafall.engine.agent.AccessibilityActionExecutor
import dev.ankanbera.berafall.engine.agent.AgentEvent
import dev.ankanbera.berafall.engine.agent.AgentOrchestrator
import dev.ankanbera.berafall.engine.voice.SttEvent
import dev.ankanbera.berafall.overlay.FloatingBubbleState
import dev.ankanbera.berafall.overlay.OverlayController
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Core event-driven AccessibilityService.
 * - Uses TYPE_ACCESSIBILITY_OVERLAY (zero SYSTEM_ALERT_WINDOW needed).
 * - Excludes BeraFall's own overlay window IDs so the assistant never confuses its bubble/pointer with app UI.
 * - Auto-hides pointer/highlight before takeScreenshot().
 */
class BeraFallAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var overlayController: OverlayController
        private set
    private lateinit var actionExecutor: AccessibilityActionExecutor
    private lateinit var orchestrator: AgentOrchestrator

    private var activeListenJob: Job? = null
    private var activeAgentJob: Job? = null
    private var confirmDeferred: CompletableDeferred<Boolean>? = null
    private var excludedWindowIds: Set<Int> = emptySet()

    @Volatile
    private var lastForegroundPackage: String = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayController = OverlayController(
            service = this,
            onBubbleTap = { startVoiceCommand() },
            onStopRequested = { stopEverything() },
            onConfirmApproved = { confirmDeferred?.complete(true) },
            onConfirmCancelled = { confirmDeferred?.complete(false) },
            onHandoverDismissed = {
                overlayController.clearPointerAndHighlight()
                overlayController.updateBubbleState(FloatingBubbleState.Idle)
            }
        )
        actionExecutor = AccessibilityActionExecutor(this, overlayController)

        val app = application as BeraFallApp
        orchestrator = AgentOrchestrator(
            llmEngine = app.container.llmEngine,
            actionExecutor = actionExecutor,
            observeScreen = { needScreenshot -> captureCurrentSnapshot(needScreenshot) },
            awaitUserConfirm = { request -> waitForConfirm(request) },
            onEvent = { event -> handleAgentEvent(event) }
        )

        instance = this
        _isConnected.value = true
        overlayController.attach()
        overlayController.updateBubbleState(FloatingBubbleState.Idle)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val type = event.eventType
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            type == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            refreshOverlayWindowIds()
        }
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg == packageName && (event.windowId == -1 || event.windowId in excludedWindowIds)) {
            return
        }
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg.isNotBlank()) {
            lastForegroundPackage = pkg
        }
    }

    /** Called by WakeWordForegroundService when "BeraFall" (or custom phrase) is matched. */
    fun onWakeTriggered() {
        overlayController.updateBubbleState(FloatingBubbleState.Listening)
        startVoiceCommand()
    }

    fun showDemoOverlay() {
        overlayController.attach()
        overlayController.showOverlayDemo()
    }

    fun startVoiceCommand() {
        activeListenJob?.cancel()
        activeAgentJob?.cancel()
        overlayController.clearPointerAndHighlight()
        overlayController.updateBubbleState(FloatingBubbleState.Listening)

        val app = application as BeraFallApp
        activeListenJob = scope.launch {
            val settings = app.container.settingsRepository.settingsFlow.first()
            val stt = app.container.createSttEngine(settings.sttEngine)
            stt.listen(settings.languageTag).collect { ev ->
                when (ev) {
                    SttEvent.Ready -> overlayController.updateBubbleState(FloatingBubbleState.Listening)
                    is SttEvent.Partial -> if (ev.text.isNotBlank()) {
                        overlayController.updateBubbleState(FloatingBubbleState.Working(ev.text))
                    }
                    is SttEvent.Final -> {
                        if (ev.text.isNotBlank()) {
                            runTextCommand(ev.text)
                        } else {
                            overlayController.updateBubbleState(FloatingBubbleState.Idle)
                        }
                    }
                    is SttEvent.Error -> {
                        overlayController.updateBubbleState(FloatingBubbleState.Working(ev.message))
                    }
                }
            }
        }
    }

    fun runTextCommand(command: String) {
        activeAgentJob?.cancel()
        val app = application as BeraFallApp
        activeAgentJob = scope.launch {
            val settings = app.container.settingsRepository.settingsFlow.first()
            orchestrator.runGoal(command, settings)
        }
    }

    fun stopEverything() {
        activeListenJob?.cancel()
        activeAgentJob?.cancel()
        confirmDeferred?.complete(false)
        orchestrator.stopImmediately()
        overlayController.clearPointerAndHighlight()
        overlayController.updateBubbleState(FloatingBubbleState.Idle)
    }

    private suspend fun captureCurrentSnapshot(needScreenshot: Boolean): ScreenSnapshot? {
        val root = rootInActiveWindow
        val elements = ScreenTreeSerializer.collectElements(root)
        val pkg = root?.packageName?.toString()?.takeIf { it != packageName } ?: lastForegroundPackage
        val jpeg = if (needScreenshot) {
            ScreenshotHelper.captureJpeg(
                service = this,
                beforeCaptureHideOverlay = { overlayController.hideTemporarilyForScreenshot() },
                afterCaptureShowOverlay = { overlayController.restoreAfterScreenshot() }
            )
        } else {
            null
        }
        return ScreenSnapshot(
            packageName = pkg,
            elements = elements,
            screenshotJpeg = jpeg
        )
    }

    private suspend fun waitForConfirm(request: ConfirmRequest): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        confirmDeferred = deferred
        overlayController.updateBubbleState(FloatingBubbleState.WaitingConfirm(request))
        return deferred.await()
    }

    private fun handleAgentEvent(event: AgentEvent) {
        when (event) {
            is AgentEvent.Status -> overlayController.updateBubbleState(FloatingBubbleState.Working(event.text))
            is AgentEvent.NeedsConfirm -> overlayController.updateBubbleState(FloatingBubbleState.WaitingConfirm(event.request))
            is AgentEvent.Handover -> {
                overlayController.clearPointerAndHighlight()
                overlayController.updateBubbleState(FloatingBubbleState.Handover(event.message))
            }
            is AgentEvent.Finished -> overlayController.updateBubbleState(FloatingBubbleState.Working(event.message))
        }
    }

    private fun refreshOverlayWindowIds() {
        excludedWindowIds = runCatching {
            windows.filter { it.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY }
                .map { it.id }
                .toSet()
        }.getOrDefault(emptySet())
    }

    override fun onInterrupt() {
        stopEverything()
    }

    override fun onDestroy() {
        activeListenJob?.cancel()
        activeAgentJob?.cancel()
        scope.cancel()
        overlayController.detach()
        if (instance === this) instance = null
        _isConnected.value = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: BeraFallAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
