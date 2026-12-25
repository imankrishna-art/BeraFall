package dev.ankanbera.berafall.engine.voice

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * 2-Layer Battery-Saver Wake Word Engine:
 * - Layer 1 (Always-on ultra-low CPU): AudioRecord PCM16 energy/RMS VAD gate.
 *   Silence frames are overwritten in-place and immediately discarded (zero disk/network I/O).
 *   (When Silero VAD ONNX is bundled into assets/vad/, swap EnergyGate with Silero ONNX session.)
 * - Layer 2 (Triggered only when speech is detected): Short micro-STT check via SpeechRecognizer
 *   matching user-configured wake phrases (default: "BeraFall"; customizable e.g. "Nova", "Jarvis", "Hey Bera").
 *
 * Strictly privacy-preserving: pauses during phone calls and discards all non-matching audio.
 */
class TwoLayerWakeWordEngine(
    private val context: Context,
    private val languageTagProvider: () -> String,
    private val batterySaverProvider: () -> Boolean
) : WakeWordEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(AudioManager::class.java)

    @Volatile
    private var wakePhrase: String = "BeraFall"

    @Volatile
    private var paused: Boolean = false

    @Volatile
    private var checkingWakePhrase: Boolean = false

    private var listenerJob: Job? = null
    private var activeCallback: (() -> Unit)? = null
    private var wakeRecognizer: SpeechRecognizer? = null

    @SuppressLint("MissingPermission")
    override fun start(wakePhrase: String, onWakeDetected: () -> Unit) {
        stop()
        this.wakePhrase = wakePhrase.trim().ifEmpty { "BeraFall" }
        this.activeCallback = onWakeDetected
        this.paused = false

        listenerJob = scope.launch {
            val sampleRate = 16_000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(3200)

            val record = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            }.getOrNull() ?: return@launch

            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                return@launch
            }

            val frame = ShortArray(512) // ~32ms window; reused in-place (zero allocation in silence)
            var speechFrames = 0
            val triggerFrames = 4

            try {
                record.startRecording()
                while (isActive) {
                    if (paused || checkingWakePhrase || isInCall()) {
                        speechFrames = 0
                        delay(if (batterySaverProvider()) 350L else 180L)
                        continue
                    }

                    val read = record.read(frame, 0, frame.size)
                    if (read <= 0) {
                        delay(50L)
                        continue
                    }

                    val rms = computeRms(frame, read)
                    val threshold = if (batterySaverProvider()) 1350.0 else 1050.0
                    if (rms >= threshold) {
                        speechFrames++
                        if (speechFrames >= triggerFrames) {
                            speechFrames = 0
                            // Release mic briefly so Layer 2 SpeechRecognizer can check the phrase.
                            runCatching { record.stop() }
                            runLayer2PhraseCheck()
                            while (isActive && checkingWakePhrase) {
                                delay(120L)
                            }
                            if (isActive && !paused) {
                                runCatching { record.startRecording() }
                            }
                        }
                    } else {
                        speechFrames = (speechFrames - 1).coerceAtLeast(0)
                        if (batterySaverProvider()) delay(20L)
                    }
                }
            } finally {
                runCatching { record.stop() }
                runCatching { record.release() }
            }
        }
    }

    override fun updatePhrase(wakePhrase: String) {
        this.wakePhrase = wakePhrase.trim().ifEmpty { "BeraFall" }
    }

    override fun pause() {
        paused = true
        mainHandler.post { destroyWakeRecognizer() }
    }

    override fun resume() {
        paused = false
    }

    override fun stop() {
        paused = true
        listenerJob?.cancel()
        listenerJob = null
        activeCallback = null
        mainHandler.post { destroyWakeRecognizer() }
    }

    private fun runLayer2PhraseCheck() {
        checkingWakePhrase = true
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context) || paused) {
                checkingWakePhrase = false
                return@post
            }

            destroyWakeRecognizer()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            wakeRecognizer = sr
            var matched = false

            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onError(error: Int) {
                    finishCheck(false)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val candidates = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .orEmpty()
                    if (!matched && matchesWakePhrase(candidates)) {
                        matched = true
                        finishCheck(true)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val candidates = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .orEmpty()
                    finishCheck(!matched && matchesWakePhrase(candidates))
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTagProvider())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            sr.startListening(intent)

            // Hard cap the Layer-2 wake window to 3.2s so non-wake audio is discarded fast.
            mainHandler.postDelayed({
                if (checkingWakePhrase) finishCheck(false)
            }, 3200L)
        }
    }

    private fun finishCheck(didMatch: Boolean) {
        if (!checkingWakePhrase) return
        destroyWakeRecognizer()
        checkingWakePhrase = false
        if (didMatch) {
            activeCallback?.invoke()
        }
    }

    private fun matchesWakePhrase(candidates: List<String>): Boolean {
        val targetNorm = normalize(wakePhrase)
        if (targetNorm.isEmpty()) return false
        val aliases = buildSet {
            add(targetNorm)
            if (targetNorm == "berafall") {
                add("berafol")
                add("barafall")
                add("verafall")
                add("বেড়াফল")
                add("বেরাফল")
            }
        }
        return candidates.any { raw ->
            val heard = normalize(raw)
            aliases.any { alias -> heard.contains(alias) }
        }
    }

    private fun normalize(input: String): String =
        input.lowercase().replace(Regex("[\\s\\p{Punct}]+"), "")

    private fun computeRms(samples: ShortArray, count: Int): Double {
        var sum = 0.0
        for (i in 0 until count) {
            val s = samples[i].toDouble()
            sum += s * s
        }
        return sqrt(sum / count.coerceAtLeast(1))
    }

    private fun isInCall(): Boolean {
        val mode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }

    private fun destroyWakeRecognizer() {
        wakeRecognizer?.let {
            runCatching { it.cancel() }
            runCatching { it.destroy() }
        }
        wakeRecognizer = null
    }
}
