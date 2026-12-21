package com.friday.assistant

import androidx.test.platform.app.InstrumentationRegistry
import com.friday.assistant.audio.MicStatus
import com.friday.assistant.domain.*
import com.friday.assistant.speech.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LabPipelineTest {
    @Test fun realModelProcessesBoundedSegmentAndClearsIt() = runBlocking {
        val runner = InstrumentationRegistry.getInstrumentation()
        val bytes = runner.context.assets.open("next.pcm").use { it.readBytes() }
        val raw = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val samples = ShortArray(raw.remaining()).also { raw.get(it) }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        lateinit var captured: Segment
        val input = AudioInput { _, segment, report ->
            captured = segment
            segment.append(samples, samples.size)
            report(MicStatus(running = true))
            while (!segment.finish.get()) delay(10)
        }
        val controller = VoiceLab(scope, WhisperEngine(runner.targetContext.assets), input)
        try {
            withTimeout(30000) {
                assertEquals(Model.READY, controller.model.first { it != Model.CHECKING })
                withContext(Dispatchers.Main) { controller.start(Preferences()) }
                controller.state.first { it.phase == Phase.LISTENING }
                withContext(Dispatchers.Main) { controller.finish() }
                val final = controller.state.first { !it.busy }
                assertEquals(Phase.DONE, final.phase)
                assertTrue(final.result?.text?.isNotBlank() == true)
                assertFalse(final.mic.running)
                scope.coroutineContext.job.children.toList().joinAll()
                assertTrue(captured.samples.all { it == 0f })
                withContext(Dispatchers.Main) { controller.cancel(clear = true) }
                assertNull(controller.state.value.result)
            }
        } finally { scope.cancel() }
    }

    @Test fun cancellingDuringCaptureNeverOpensDecoder() = runBlocking {
        val owner = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        var opened = false
        val engine = object : SpeechRecognitionEngine {
            override fun check() = Model.READY
            override fun open(): SpeechSession { opened = true; error("unexpected decode") }
        }
        val lab = VoiceLab(owner, engine, AudioInput { _, _, report ->
            report(MicStatus(running = true))
            awaitCancellation()
        })
        try {
            withTimeout(5000) {
                lab.model.first { it == Model.READY }
                withContext(Dispatchers.Main) { lab.start(Preferences()) }
                lab.state.first { it.phase == Phase.LISTENING }
                withContext(Dispatchers.Main) { lab.cancel() }
                owner.coroutineContext.job.children.toList().joinAll()
                assertEquals(Phase.CANCELLED, lab.state.value.phase)
                assertFalse(opened)
            }
        } finally { owner.cancel() }
    }
}
