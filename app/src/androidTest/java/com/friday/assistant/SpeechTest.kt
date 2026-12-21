package com.friday.assistant

import android.os.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.friday.assistant.domain.*
import com.friday.assistant.speech.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class LabPresentationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun missingModelLoadingFailureAndStopControl() {
        var readiness by mutableStateOf(Model.MISSING)
        var lab by mutableStateOf(LabState())
        compose.runOnUiThread {
            compose.activity.setContent {
                Column {
                    LabFeedback(readiness, lab)
                    if (lab.busy) StopButton("Cancel") { lab = lab.cancelled() }
                }
            }
        }
        compose.onNodeWithText("Model required", substring = true).assertExists()
        compose.runOnIdle { readiness = Model.READY; lab = LabState(Phase.LOADING) }
        compose.onNodeWithText("Loading model").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Recognition cancelled").assertExists()
        compose.runOnIdle { lab = LabState(Phase.ERROR, error = "No speech detected") }
        compose.onNodeWithText("No speech detected").assertExists()
    }

    @Test fun controlledEngineResultIsDisplayedVerbatim() {
        val engine = object : SpeechRecognitionEngine {
            override fun check() = Model.READY
            override fun open() = object : SpeechSession {
                override fun decode(samples: FloatArray, count: Int, language: Language) = Transcript("Call edu!")
                override fun abort() = Unit
                override fun close() = Unit
            }
        }
        val result = engine.open().use { it.decode(floatArrayOf(), 0, Language.AUTO) }
        compose.runOnUiThread {
            compose.activity.setContent { LabFeedback(engine.check(), LabState(Phase.DONE, result = result)) }
        }
        compose.onNodeWithText("Call edu!").assertExists()
        compose.onNodeWithText("ANSWER_CALL").assertExists()
        compose.onNodeWithText("Diagnostic mode — no action executed.").assertExists()
    }
}

// This test loads the real ARM64 library and model. Only synthetic test assets are used.
class OfflineInferenceTest {
    @Test fun decodeSyntheticFixtures() {
        val runner = InstrumentationRegistry.getInstrumentation()
        val engine = WhisperEngine(runner.targetContext.assets)
        assertEquals(Model.READY, engine.check())
        val power = runner.targetContext.getSystemService(PowerManager::class.java)
        val cases = listOf(
            Triple("english", Language.ENGLISH, "Hey Friday, play music."),
            Triple("tamil", Language.TAMIL, "அடுத்த பாடல்"),
            Triple("tanglish", Language.AUTO, "Volume increase pannu"),
            Triple("play", Language.ENGLISH, "Play music."),
            Triple("answer", Language.ENGLISH, "Answer the call."),
            Triple("next", Language.ENGLISH, "Next song."),
            Triple("volume", Language.ENGLISH, "Volume up."),
            Triple("paattu", Language.TAMIL, "பாட்டு போடு."),
            Triple("mixed", Language.AUTO, "Call edu."),
            Triple("english", Language.ENGLISH, "Hey Friday, play music.")
        )
        var englishDecoded = false
        for ((name, language, target) in cases) {
            val bytes = runner.context.assets.open("$name.pcm").use { it.readBytes() }
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val pcm = FloatArray(buffer.remaining()) { buffer.get() / 32768f }
            val memoryBefore = Debug.getPss()
            val before = SystemClock.elapsedRealtime()
            val cpu = Process.getElapsedCpuTime()
            val observation = engine.open().use { session ->
                val initialized = SystemClock.elapsedRealtime()
                val result = try { session.decode(pcm, pcm.size, language) }
                    catch (e: RecognitionFailure) {
                        if (!e.detail.startsWith("No speech")) throw e
                        Transcript("")
                    }
                val end = SystemClock.elapsedRealtime()
                val cpuTime = Process.getElapsedCpuTime() - cpu
                val output = CommandPreview.analyze(result.text)
                val reference = CommandPreview.analyze(target)
                if (name == "english" && result.text.isNotBlank()) englishDecoded = true
                val script = result.text.any { it.code in 0x0B80..0x0BFF }
                "fixture=$name loadMs=${initialized-before} decodeMs=${end-initialized} cpuMs=$cpuTime " +
                    "pssKiB=$memoryBefore/${Debug.getPss()} thermal=${power?.currentThermalStatus} " +
                    "chars=${result.text.length} tamilScript=$script auto=${result.detected} " +
                    "exact=${result.text.trim().equals(target,true)} preview=${output.intent} " +
                    "match=${reference.intent == output.intent}"
            }
            pcm.fill(0f)
            runner.sendStatus(2, Bundle().apply { putString("stream", "\n$observation\n") })
        }
        assertTrue("Real decoder returned no English result", englishDecoded)
    }
}
