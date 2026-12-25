package dev.ankanbera.berafall.engine.voice

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dev.ankanbera.berafall.BeraFallApp
import dev.ankanbera.berafall.MainActivity
import dev.ankanbera.berafall.R
import dev.ankanbera.berafall.accessibility.BeraFallAccessibilityService
import dev.ankanbera.berafall.core.config.AppConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Battery-saver background microphone foreground service (Android 14+ compliant).
 * Runs ONLY lightweight Layer-1 VAD + Layer-2 wake-phrase matcher; never keeps the LLM loaded while idle.
 */
class WakeWordForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var wakeWordEngine: TwoLayerWakeWordEngine

    @Volatile
    private var currentLanguageTag: String = AppConstants.DEFAULT_LANGUAGE_TAG

    @Volatile
    private var currentBatterySaver: Boolean = true

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val app = application as BeraFallApp
        wakeWordEngine = TwoLayerWakeWordEngine(
            context = this,
            languageTagProvider = { currentLanguageTag },
            batterySaverProvider = { currentBatterySaver }
        )

        scope.launch {
            app.container.settingsRepository.settingsFlow.collect { s ->
                currentLanguageTag = s.languageTag
                currentBatterySaver = s.batterySaverMode
                wakeWordEngine.updatePhrase(s.wakeWord)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                wakeWordEngine.stop()
                _isRunning.value = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_PHRASE -> {
                val phrase = intent.getStringExtra(EXTRA_WAKE_WORD).orEmpty()
                wakeWordEngine.updatePhrase(phrase)
                return START_STICKY
            }
            ACTION_PAUSE -> {
                wakeWordEngine.pause()
                return START_STICKY
            }
            ACTION_RESUME -> {
                wakeWordEngine.resume()
                return START_STICKY
            }
            else -> {
                val phrase = intent?.getStringExtra(EXTRA_WAKE_WORD) ?: AppConstants.DEFAULT_WAKE_WORD
                val notification = buildNotification(phrase)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        AppConstants.WAKE_NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    )
                } else {
                    startForeground(AppConstants.WAKE_NOTIFICATION_ID, notification)
                }
                _isRunning.value = true
                wakeWordEngine.start(phrase) {
                    onWakeMatched()
                }
                return START_STICKY
            }
        }
    }

    private fun onWakeMatched() {
        val a11y = BeraFallAccessibilityService.instance
        if (a11y != null) {
            a11y.onWakeTriggered()
        } else {
            val openIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_WAKE_TRIGGERED, true)
            }
            startActivity(openIntent)
        }
    }

    private fun buildNotification(phrase: String) = NotificationCompat.Builder(
        this,
        AppConstants.WAKE_NOTIFICATION_CHANNEL_ID
    )
        .setSmallIcon(R.drawable.ic_berafall_logo)
        .setContentTitle("BeraFall Wake Word: \"$phrase\"")
        .setContentText(getString(R.string.wake_notification_text))
        .setOngoing(true)
        .setSilent(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .addAction(
            android.R.drawable.ic_media_pause,
            getString(R.string.stop_action),
            PendingIntent.getService(
                this,
                1,
                Intent(this, WakeWordForegroundService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .build()

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            AppConstants.WAKE_NOTIFICATION_CHANNEL_ID,
            getString(R.string.wake_notification_channel),
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        wakeWordEngine.stop()
        _isRunning.value = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "dev.ankanbera.berafall.action.WAKE_START"
        const val ACTION_STOP = "dev.ankanbera.berafall.action.WAKE_STOP"
        const val ACTION_PAUSE = "dev.ankanbera.berafall.action.WAKE_PAUSE"
        const val ACTION_RESUME = "dev.ankanbera.berafall.action.WAKE_RESUME"
        const val ACTION_UPDATE_PHRASE = "dev.ankanbera.berafall.action.WAKE_UPDATE_PHRASE"
        const val EXTRA_WAKE_WORD = "wake_word"
        const val EXTRA_WAKE_TRIGGERED = "wake_triggered"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context, wakePhrase: String) {
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_WAKE_WORD, wakePhrase)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun updatePhrase(context: Context, wakePhrase: String) {
            if (!_isRunning.value) return
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                action = ACTION_UPDATE_PHRASE
                putExtra(EXTRA_WAKE_WORD, wakePhrase)
            }
            context.startService(intent)
        }
    }
}
