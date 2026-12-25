package dev.ankanbera.berafall.engine.voice

/**
 * 2-Layer Battery-Saver Wake Word pipeline:
 * Layer 1: Silero VAD (~2 MB) gates silence with minimal CPU/battery usage.
 * Layer 2: Open-vocabulary KWS (sherpa-onnx) or micro-STT checks short speech windows
 *          against the user-customized wake phrase (default: "BeraFall").
 *
 * Non-matching audio buffers are discarded immediately and never recorded or uploaded.
 */
interface WakeWordEngine {
    fun start(wakePhrase: String, onWakeDetected: () -> Unit)
    fun updatePhrase(wakePhrase: String)
    fun pause()
    fun resume()
    fun stop()
}
