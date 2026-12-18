package com.friday.assistant

import com.friday.assistant.domain.*
import com.friday.assistant.domain.Action.*
import com.friday.assistant.domain.Decision.*
import org.junit.Assert.assertEquals
import org.junit.Test

class PolicyTest {
    private val ready = State(Lock.UNLOCKED, Access.GRANTED, Capability.AVAILABLE)
    private val locked = ready.copy(lock = Lock.LOCKED)
    private val both = listOf(ready, locked)
    private fun expect(result: Decision, action: Action, state: State) =
        assertEquals("$action in $state", result, Policy.authorize(action, state))

    @Test fun answerNeedsRinging() = checkIncoming(ANSWER)
    @Test fun rejectNeedsRinging() = checkIncoming(REJECT)
    private fun checkIncoming(action: Action) {
        for (state in both) for (call in CallState.entries) {
            expect(if (call == CallState.RINGING) ALLOWED else BLOCKED, action, state.copy(call = call))
        }
    }

    @Test fun disconnectNeedsActive() {
        for (state in both) for (call in CallState.entries) {
            expect(if (call == CallState.ACTIVE) ALLOWED else BLOCKED,
                END, state.copy(call = call, disconnectSupported = true))
        }
    }

    @Test fun activeAloneCannotDisconnect() {
        val state = locked.copy(call = CallState.ACTIVE)
        assertEquals(CONDITIONAL, Policy.rule(END, state))
        expect(BLOCKED, END, state)
        expect(BLOCKED, END, state.copy(disconnectSupported = false))
    }

    @Test fun unlockingNeverAllowed() { both.forEach { expect(BLOCKED, UNLOCK, it) } }
    @Test fun privateDataAlwaysBlocked() { both.forEach { expect(BLOCKED, PRIVATE_DATA, it) } }
    @Test fun unknownCommandBlocked() { both.forEach { expect(BLOCKED, UNKNOWN, it) } }

    @Test fun settingsAndLockNeedUnlocked() {
        for (action in listOf(LOCK, SETTINGS)) {
            expect(ALLOWED, action, ready)
            expect(BLOCKED, action, locked)
        }
    }

    @Test fun launchNeedsPositiveEvidenceWhileLocked() {
        assertEquals(CONDITIONAL, Policy.rule(OPEN_APP, locked))
        expect(BLOCKED, OPEN_APP, locked)
        expect(BLOCKED, OPEN_APP, locked.copy(safeLockedLaunch = false))
        expect(ALLOWED, OPEN_APP, locked.copy(safeLockedLaunch = true))
        expect(ALLOWED, OPEN_APP, ready)
    }

    @Test fun pausedVolumeRequiresOptInWhileLocked() {
        val state = locked.copy(media = Media.PAUSED)
        assertEquals(CONDITIONAL, Policy.rule(VOLUME, state))
        expect(BLOCKED, VOLUME, state)
        expect(ALLOWED, VOLUME, state.copy(allowPausedVolume = true))
        expect(ALLOWED, VOLUME, ready.copy(media = Media.PAUSED))
    }

    @Test fun mediaRequiresMatchingState() {
        for (state in both) {
            val playing = state.copy(media = Media.PLAYING)
            val paused = state.copy(media = Media.PAUSED)
            for (action in listOf(VOLUME, NEXT, PREVIOUS, PAUSE)) expect(ALLOWED, action, playing)
            for (action in listOf(NEXT, PREVIOUS, RESUME)) expect(ALLOWED, action, paused)
            expect(ALLOWED, PLAY, state.copy(media = Media.INACTIVE))
            expect(BLOCKED, PAUSE, paused)
            expect(BLOCKED, RESUME, playing)
            expect(BLOCKED, PLAY, playing)
        }
    }

    @Test fun missingPermissionFailsClosed() {
        for (access in listOf(Access.MISSING, Access.UNKNOWN)) {
            expect(BLOCKED, ANSWER, ready.copy(call = CallState.RINGING, permission = access))
        }
    }

    @Test fun onlyAvailableCapabilityAuthorizes() {
        for (cap in Capability.entries) {
            expect(if (cap == Capability.AVAILABLE) ALLOWED else BLOCKED, SETTINGS, ready.copy(capability = cap))
        }
    }

    @Test fun unknownStateAndIncompleteConditionsFailClosed() {
        for (action in Action.entries) {
            expect(BLOCKED, action, ready.copy(lock = Lock.UNKNOWN, safeLockedLaunch = true,
                media = Media.PAUSED, allowPausedVolume = true, call = CallState.ACTIVE, disconnectSupported = true))
            expect(BLOCKED, action, State())
        }
        for (action in listOf(PLAY, PAUSE, RESUME, NEXT, PREVIOUS, VOLUME)) {
            expect(BLOCKED, action, locked.copy(allowPausedVolume = true))
        }
    }
}
