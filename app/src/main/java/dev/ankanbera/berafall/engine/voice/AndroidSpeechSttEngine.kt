package dev.ankanbera.berafall.engine.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Option A (Default, 0 MB extra): Android built-in SpeechRecognizer (bn-BD / bn-IN / 50 languages).
 * Prefers offline recognition when the matching offline voice pack is installed on the phone.
 */
class AndroidSpeechSttEngine(
    private val context: Context
) : SttEngine {

    override val isOfflineGuaranteed: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    override fun listen(languageTag: String): Flow<SttEvent> = callbackFlow {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                trySend(SttEvent.Error("এই ফোনে Speech Recognition পাওয়া যায়নি"))
                close()
                return@post
            }

            destroyRecognizer()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = sr

            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    trySend(SttEvent.Ready)
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "মাইক্রোফোন পড়া যায়নি"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "মাইক্রোফোন পারমিশন দিন"
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "অফলাইন প্যাক নেই — নেটওয়ার্ক লাগবে"
                        SpeechRecognizer.ERROR_NO_MATCH -> "কিছু বোঝা যায়নি — আবার বলুন"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কোনো কথা শোনা যায়নি"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "SpeechRecognizer ব্যস্ত — একটু পর চেষ্টা করুন"
                        else -> "ভয়েস এরর ($error)"
                    }
                    trySend(SttEvent.Error(message))
                    close()
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    trySend(SttEvent.Final(text))
                    close()
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    if (text.isNotEmpty()) trySend(SttEvent.Partial(text))
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            sr.startListening(intent)
        }

        awaitClose {
            mainHandler.post { destroyRecognizer() }
        }
    }

    override fun stop() {
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            destroyRecognizer()
        }
    }

    private fun destroyRecognizer() {
        recognizer?.let {
            runCatching { it.cancel() }
            runCatching { it.destroy() }
        }
        recognizer = null
    }
}
