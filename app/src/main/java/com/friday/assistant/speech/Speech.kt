package com.friday.assistant.speech

import com.friday.assistant.domain.Language
import com.friday.assistant.audio.MicStatus
import java.util.concurrent.atomic.AtomicBoolean

enum class Model(val label: String) {
    CHECKING("Verifying"), READY("Ready"), MISSING("Model required"),
    CORRUPT("Model corrupted"), UNSUPPORTED("Unsupported"), FAILED("Model check failed")
}
enum class Phase(val label: String) {
    IDLE("Idle"), STARTING("Starting"), LISTENING("Listening"), LOADING("Loading model"),
    PROCESSING("Processing"), DONE("Ready"), CANCELLED("Cancelled"), ERROR("Error"),
    INTERRUPTED("Interrupted")
}
data class Transcript(val text: String, val detected: String? = null)
data class LabState(
    val phase: Phase = Phase.IDLE, val mic: MicStatus = MicStatus(),
    val result: Transcript? = null, val error: String? = null,
    val initMs: Long? = null, val inferenceMs: Long? = null,
    val timedOut: Boolean = false
) {
    val capturing get() = phase == Phase.STARTING || phase == Phase.LISTENING
    val busy get() = capturing || phase == Phase.LOADING || phase == Phase.PROCESSING
    fun cancelled() = LabState(Phase.CANCELLED, error = "Recognition cancelled")
    fun stopped(timeout: Boolean) = copy(
        phase = Phase.LOADING, mic = mic.copy(running = false, level = 0f), timedOut = timeout)
}

class RecognitionFailure(val detail: String) : Exception()

interface SpeechRecognitionEngine {
    fun check(): Model
    fun open(): SpeechSession
}

interface SpeechSession : AutoCloseable {
    fun decode(samples: FloatArray, count: Int, language: Language): Transcript
    fun abort()
}

// A single, fixed-size 16 kHz segment. No queue, disk file or transcript history.
class Segment(seconds: Int) {
    init { require(seconds in 3..30) }
    val samples = FloatArray(seconds * 16000)
    var size = 0
        private set
    val full get() = size == samples.size
    private var voiced = 0
    val hasSignal get() = size >= 4000 && voiced >= 160
    val finish = AtomicBoolean(false)

    fun append(data: ShortArray, count: Int) {
        for (i in 0 until minOf(count, samples.size - size)) {
            val value = data[i] / 32768f
            samples[size++] = value
            if (kotlin.math.abs(value) > 0.003f) voiced++
        }
    }

    fun clear() {
        samples.fill(0f)
        size = 0
        voiced = 0
    }
}
