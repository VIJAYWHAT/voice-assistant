package com.friday.assistant.speech

import android.Manifest.permission.*
import android.content.Context
import android.os.SystemClock
import com.friday.assistant.audio.*
import com.friday.assistant.domain.*
import com.friday.assistant.platform.granted
import com.friday.assistant.platform.lockState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal fun interface AudioInput {
    suspend fun read(config: Preferences, segment: Segment, report: suspend (MicStatus) -> Unit)
}

internal class PhoneInput(private val app: Context) : AudioInput {
    override suspend fun read(config: Preferences, segment: Segment, report: suspend (MicStatus) -> Unit) {
        if (app.lockState() != Lock.UNLOCKED) throw Interrupted("Unlock to start a session")
        if (!app.granted(RECORD_AUDIO)) throw Interrupted("Microphone permission required")
        if (config.bluetoothRequired && !app.granted(BLUETOOTH_CONNECT))
            throw Interrupted("Bluetooth permission required")
        app.capture(config.source, segment, config.fallback, report)
    }
}

// Called on Main. A cancelled worker cannot write UI state or start a second inference.
internal class VoiceLab(
    private val scope: CoroutineScope, private val engine: SpeechRecognitionEngine,
    private val audio: AudioInput, private val now: () -> Long = SystemClock::elapsedRealtime
) {
    private val status = MutableStateFlow(LabState())
    val state = status.asStateFlow()
    private val readiness = MutableStateFlow(Model.CHECKING)
    val model = readiness.asStateFlow()
    private var worker: Job? = null
    private var segment: Segment? = null
    @Volatile private var decoder: SpeechSession? = null
    private var config = Preferences()

    init {
        scope.launch {
            readiness.value = try { withContext(Dispatchers.IO) { engine.check() } }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { Model.FAILED }
        }
    }

    fun start(settings: Preferences, checkOnly: Boolean = false) {
        if (worker?.isCompleted == false) {
            // A cancelled decode can take a moment to unwind. Say so instead of ignoring the tap.
            if (!state.value.busy) status.update { it.copy(error = "Previous session is still stopping. Try again shortly.") }
            return
        }
        if (model.value != Model.READY) {
            status.value = LabState(Phase.ERROR, error = model.value.label)
            return
        }
        config = settings
        status.value = LabState(if (checkOnly) Phase.LOADING else Phase.STARTING)
        worker = scope.launch {
            try {
                val clip = Segment(settings.timeout)
                segment = clip
                if (!checkOnly) {
                    withContext(Dispatchers.IO) {
                        audio.read(settings, clip) { update ->
                            withContext(Dispatchers.Main.immediate) {
                                status.value = LabState(Phase.LISTENING, mic = update)
                            }
                        }
                    }
                    val timeout = !clip.finish.get()
                    status.value = status.value.stopped(timeout)
                    if (!clip.hasSignal) throw RecognitionFailure(
                        if (timeout) "Time limit reached. No speech detected." else "No speech detected. Try speaking closer.")
                }
                withContext(Dispatchers.Default) {
                    val before = now()
                    engine.open().use { session ->
                        decoder = session
                        val loaded = now()
                        ensureActive()
                        withContext(Dispatchers.Main.immediate) {
                            status.update { it.copy(initMs = loaded - before,
                                phase = if (checkOnly) Phase.LOADING else Phase.PROCESSING) }
                        }
                        val result = if (checkOnly) null else session.decode(clip.samples, clip.size, settings.language)
                        val elapsed = now() - loaded
                        withContext(Dispatchers.Main.immediate) {
                            status.update { it.copy(phase = Phase.DONE, result = result,
                                inferenceMs = if (checkOnly) null else elapsed) }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (problem: Throwable) {
                // An aborted decoder or a recorder stopped by Cancel can still fail with an ordinary
                // exception. Cancel and Clear own the state then. Never replace it with a late error.
                ensureActive()
                when (problem) {
                    is Interrupted -> fail(problem.reason, Phase.INTERRUPTED)
                    is RecognitionFailure -> fail(problem.detail)
                    is OutOfMemoryError -> fail("Insufficient memory. Close other applications before retrying.")
                    is LinkageError -> fail("Native library unavailable. Install the ARM64 build.")
                    is Exception -> fail("Audio or recognition interrupted. Check permissions and try again.")
                    else -> throw problem
                }
            } finally {
                decoder = null
                segment?.clear()
                segment = null
            }
        }
    }

    fun recheck(context: Context) {
        if (state.value.busy && (!context.granted(RECORD_AUDIO) ||
                (config.bluetoothRequired && !context.granted(BLUETOOTH_CONNECT)))) {
            cancel()
            fail("Permission revoked", Phase.INTERRUPTED)
        }
    }

    fun finish() { segment?.finish?.set(true) }

    fun cancel(clear: Boolean = false) {
        worker?.cancel()
        decoder?.abort()
        status.value = if (clear) LabState() else status.value.cancelled()
    }

    private fun fail(message: String, phase: Phase = Phase.ERROR) {
        status.update { it.copy(phase = phase, error = message,
            mic = it.mic.copy(running = false, level = 0f)) }
    }
}
