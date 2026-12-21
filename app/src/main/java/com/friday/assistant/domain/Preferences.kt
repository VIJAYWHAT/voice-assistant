package com.friday.assistant.domain

enum class Language(val label: String, val code: Int) {
    ENGLISH("English", 1), TAMIL("Tamil", 2), AUTO("Auto", 0)
}
enum class Source(val label: String) { AUTO("Auto"), PHONE("Phone"), BLUETOOTH("Bluetooth") }
enum class Mode { Normal, Standby, Riding }
enum class CallMode { WakeWord, Direct }

data class Preferences(
    val name: String = "FRIDAY",
    val language: Language = Language.ENGLISH,
    val source: Source = Source.AUTO,
    val timeout: Int = 10,
    val fallback: Boolean = true,
    val music: String = "Spotify",
    val mode: Mode = Mode.Normal,
    val wake: String = "Hey Friday",
    val respond: Boolean = true,
    val beep: Boolean = true,
    val feedback: Boolean = true,
    val calls: CallMode = CallMode.WakeWord,
    val verifySpeaker: Boolean = false,
    val diagnosticLogging: Boolean = false
) {
    init { require(timeout in 3..30) }
    val bluetoothRequired get() = source == Source.BLUETOOTH || (source == Source.AUTO && !fallback)
}

enum class GrantStatus(val label: String) {
    NEW("Not requested"), GRANTED("Granted"), DENIED("Denied"),
    SETTINGS("Settings required"), UNSUPPORTED("Unsupported")
}

fun grantStatus(supported: Boolean, granted: Boolean, asked: Boolean, rationale: Boolean) = when {
    !supported -> GrantStatus.UNSUPPORTED
    granted -> GrantStatus.GRANTED
    rationale -> GrantStatus.DENIED
    asked -> GrantStatus.SETTINGS
    else -> GrantStatus.NEW
}
