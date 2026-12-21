package com.friday.assistant

import com.friday.assistant.audio.Interrupted
import com.friday.assistant.audio.MicOwner
import com.friday.assistant.domain.*
import com.friday.assistant.domain.PreviewIntent.*
import com.friday.assistant.speech.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class LabTest {
    @Test fun defaultsProtectPrivacy() {
        val p = Preferences()
        assertEquals("FRIDAY", p.name)
        assertEquals("Hey Friday", p.wake)
        assertEquals(Language.ENGLISH, p.language)
        assertEquals(Source.AUTO, p.source)
        assertEquals("Spotify", p.music)
        assertTrue(p.fallback)
        assertFalse(p.diagnosticLogging)
        assertFalse(p.verifySpeaker)
        assertEquals(CallMode.WakeWord, p.calls)
        assertEquals(Mode.Normal, p.mode)
    }

    @Test fun mapGrantHistoryConservatively() {
        assertEquals(GrantStatus.UNSUPPORTED, grantStatus(false, true, true, false))
        assertEquals(GrantStatus.GRANTED, grantStatus(true, true, false, false))
        assertEquals(GrantStatus.NEW, grantStatus(true, false, false, false))
        assertEquals(GrantStatus.DENIED, grantStatus(true, false, true, true))
        assertEquals(GrantStatus.SETTINGS, grantStatus(true, false, true, false))
    }

    @Test fun conflictingMicrophoneOwnerCannotCapture() = runBlocking {
        val owner = MicOwner()
        owner.run {
            assertTrue(owner.busy)
            try { owner.run { fail("second owner") }; fail("should be busy") }
            catch (_: Interrupted) { assertTrue(owner.busy) }
        }
        assertFalse(owner.busy)
    }

    @Test fun cancellationReleasesMicrophone() = runBlocking {
        val owner = MicOwner()
        val job = launch(start = CoroutineStart.UNDISPATCHED) { owner.run { awaitCancellation() } }
        job.cancelAndJoin()
        owner.run { assertTrue(owner.busy) }
        assertFalse(owner.busy)
    }

    @Test fun segmentIsBoundedAndWiped() {
        val segment = Segment(5)
        val batch = ShortArray(8192) { 16384 }
        repeat(20) { segment.append(batch, batch.size) }
        assertEquals(80000, segment.size)
        assertTrue(segment.full && segment.hasSignal)
        assertEquals(0.5f, segment.samples.first(), 0.001f)
        segment.clear()
        assertFalse(segment.hasSignal)
        assertTrue(segment.samples.all { it == 0f })
    }

    @Test fun silentInputNeverReportsSignal() {
        val segment = Segment(3)
        segment.append(ShortArray(16000), 16000)
        assertFalse(segment.hasSignal)
    }

    @Test fun recognitionStateAndCancellation() {
        val listening = LabState(Phase.LISTENING)
        assertTrue(listening.busy && listening.capturing)
        val loading = listening.stopped(true)
        assertTrue(loading.timedOut && loading.busy)
        assertFalse(loading.capturing)
        val cancelled = loading.copy(phase = Phase.PROCESSING).cancelled()
        assertEquals(Phase.CANCELLED, cancelled.phase)
        assertFalse(cancelled.busy)
        assertNull(cancelled.result)
    }

    @Test fun unavailableModelsBlockBeforeAudio() = runBlocking {
        for (problem in listOf(Model.MISSING, Model.UNSUPPORTED, Model.CORRUPT, Model.FAILED)) {
            val lab = VoiceLab(this, object : SpeechRecognitionEngine {
                override fun check() = problem
                override fun open(): SpeechSession = error("decoder must not run")
            }, AudioInput { _, _, _ -> error("mic must not run") }, { 0L })
            withTimeout(2000) { while (lab.model.value == Model.CHECKING) yield() }
            lab.start(Preferences())
            assertEquals(Phase.ERROR, lab.state.value.phase)
            assertEquals(problem.label, lab.state.value.error)
        }
    }

    private fun expect(intent: PreviewIntent, vararg phrases: String) {
        for (phrase in phrases) assertEquals(phrase, intent, CommandPreview.analyze(phrase).intent)
    }

    @Test fun normalizeWithoutChangingOriginal() {
        val text = "   HEY,  FRIDAY!  Play    Music... "
        assertEquals("play music", CommandPreview.analyze(text).normalized)
        expect(PLAY_MUSIC, text, "Hi Friday, play music.")
        expect(UNKNOWN, "Hey Friday", "Hi Friday")
    }

    @Test fun englishAliases() {
        expect(ANSWER_CALL, "Answer the call", "Attend the call")
        expect(REJECT_CALL, "Reject the call")
        expect(END_CALL, "Cut the call", "Hang up")
        expect(PAUSE_MUSIC, "Pause music")
        expect(RESUME_MUSIC, "Resume music")
        expect(NEXT_TRACK, "Next song")
        expect(PREVIOUS_TRACK, "Previous track")
        expect(VOLUME_UP, "Increase volume")
        expect(VOLUME_DOWN, "Decrease volume")
        expect(LOCK_DEVICE, "Lock my phone")
    }

    @Test fun tamilAliases() {
        expect(ANSWER_CALL, "அழைப்பை எடு.")
        expect(REJECT_CALL, "அழைப்பை நிராகரி")
        expect(PLAY_MUSIC, "பாடலை போடு")
        expect(NEXT_TRACK, "அடுத்த பாடல்")
        expect(VOLUME_UP, "சத்தத்தை அதிகரி")
    }

    @Test fun tanglishAliases() {
        expect(ANSWER_CALL, "Call edu", "Call ah attend pannu")
        expect(END_CALL, "Call ah cut pannu")
        expect(REJECT_CALL, "Call reject pannu")
        expect(PLAY_MUSIC, "Paattu podu")
        expect(PAUSE_MUSIC, "Paattu pause pannu")
        expect(NEXT_TRACK, "Next song podu", "Adutha paattu podu")
        expect(VOLUME_UP, "Volume increase pannu")
        expect(VOLUME_DOWN, "Volume kammi pannu")
        expect(LOCK_DEVICE, "Phone ah lock pannu")
    }

    @Test fun restrictAppExtraction() {
        for (text in listOf("Open WhatsApp", "WhatsApp open pannu")) {
            val preview = CommandPreview.analyze(text)
            assertEquals(OPEN_APP, preview.intent)
            assertEquals("WhatsApp", preview.application)
        }
        expect(UNKNOWN, "open", "open whatsapp and lock phone", "open private files")
    }

    @Test fun negatedCommandsFailClosed() = expect(UNKNOWN, "Do not answer the call", "don't play music",
        "never lock my phone", "call edukka vendam", "பாடலை போடாதே")
    @Test fun ambiguousCommandsFailClosed() = expect(UNKNOWN, "answer or reject the call",
        "play music, pause music", "lock phone and open camera")
    @Test fun unknownIsSafe() = expect(UNKNOWN, "", "unlock my phone", "can you read messages", "unpause music")

    @Test fun invisibleJoinersDoNotHideAliases() {
        expect(NEXT_TRACK, "அடுத்த\u200C பாடல்", "\uFEFFnext song")
        expect(PLAY_MUSIC, "play\u200B music")
    }

    @Test fun broadOrEmbeddedPhrasesFailClosed() = expect(UNKNOWN,
        "please answer the call now", "i said pause", "answer the call after lunch",
        "open whatsapp please", "open whatsapp's settings", "open maps and call mom",
        "lock my phone later", "turn up the volume to 100", "hey friday hey friday play music",
        "play music on full volume", "pick up the kids", "previous song podu podu")

    @Test fun parserReturnsDataOnly() {
        assertEquals(Preview("play music", PLAY_MUSIC), CommandPreview.analyze("play music"))
        assertFalse(Preview::class.java.declaredFields.any { it.type == Action::class.java })
    }
}
