package com.friday.assistant.domain

enum class Action {
    ANSWER, REJECT, END, PLAY, PAUSE, RESUME, NEXT, PREVIOUS, VOLUME,
    OPEN_APP, LOCK, UNLOCK, SETTINGS, PRIVATE_DATA, UNKNOWN
}

enum class Lock { LOCKED, UNLOCKED, UNKNOWN }
enum class CallState { RINGING, ACTIVE, IDLE, UNKNOWN }
enum class Media { INACTIVE, PLAYING, PAUSED, UNKNOWN }
enum class Access { GRANTED, MISSING, UNKNOWN }
enum class Capability(val label: String) {
    AVAILABLE("Available"), PERMISSION("Permission required"), ROLE("Role required"),
    UNSUPPORTED("Unsupported"), UNTESTED("Not tested"), PASSED("Passed"), FAILED("Failed")
}

data class State(
    val lock: Lock = Lock.UNKNOWN,
    val permission: Access = Access.UNKNOWN,
    val capability: Capability = Capability.UNTESTED,
    val call: CallState = CallState.UNKNOWN,
    val media: Media = Media.UNKNOWN,
    val disconnectSupported: Boolean? = null,
    val safeLockedLaunch: Boolean? = null,
    val allowPausedVolume: Boolean = false
)

enum class Decision { ALLOWED, BLOCKED, CONDITIONAL }

object Policy {
    // CONDITIONAL describes a matrix rule only. Executors require an explicit ALLOWED.
    fun rule(action: Action, state: State): Decision {
        if (state.lock == Lock.UNKNOWN) return Decision.BLOCKED
        val locked = state.lock == Lock.LOCKED
        return when (action) {
            Action.ANSWER, Action.REJECT -> requireKnown(state.call == CallState.RINGING)
            Action.END -> if (state.call == CallState.ACTIVE) Decision.CONDITIONAL else Decision.BLOCKED
            Action.PLAY -> requireKnown(state.media == Media.INACTIVE)
            Action.RESUME -> requireKnown(state.media == Media.PAUSED)
            Action.PAUSE -> requireKnown(state.media == Media.PLAYING)
            Action.NEXT, Action.PREVIOUS -> requireKnown(state.media == Media.PLAYING || state.media == Media.PAUSED)
            Action.VOLUME -> when (state.media) {
                Media.PLAYING -> Decision.ALLOWED
                Media.PAUSED -> if (locked) Decision.CONDITIONAL else Decision.ALLOWED
                else -> Decision.BLOCKED
            }
            Action.OPEN_APP -> if (locked) Decision.CONDITIONAL else Decision.ALLOWED
            Action.LOCK, Action.SETTINGS -> requireKnown(!locked)
            Action.UNLOCK, Action.PRIVATE_DATA, Action.UNKNOWN -> Decision.BLOCKED
        }
    }

    fun authorize(action: Action, state: State): Decision {
        if (state.permission != Access.GRANTED || state.capability != Capability.AVAILABLE) {
            return Decision.BLOCKED
        }
        return when (val rule = rule(action, state)) {
            Decision.CONDITIONAL -> requireKnown(when (action) {
                Action.END -> state.disconnectSupported == true
                Action.OPEN_APP -> state.safeLockedLaunch == true
                Action.VOLUME -> state.allowPausedVolume
                else -> false
            })
            else -> rule
        }
    }

    private fun requireKnown(value: Boolean) = if (value) Decision.ALLOWED else Decision.BLOCKED
}
