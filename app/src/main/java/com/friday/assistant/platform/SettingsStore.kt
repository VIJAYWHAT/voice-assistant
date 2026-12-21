package com.friday.assistant.platform

import android.content.Context
import androidx.core.content.edit
import com.friday.assistant.domain.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

// Only an explicit preference allowlist and grant-prompt flags enter private storage.
class SettingsStore(context: Context, file: String = "preferences") {
    private val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
    private val current = MutableStateFlow(read())
    val state = current.asStateFlow()

    fun asked(permission: String) = prefs.getBoolean("asked.$permission", false)
    fun markAsked(permission: String) = prefs.edit { putBoolean("asked.$permission", true) }

    private inline fun <reified T : Enum<T>> option(key: String, default: T) =
        enumValues<T>().firstOrNull { it.name == prefs.getString(key, null) } ?: default

    private fun read(): Preferences {
        val d = Preferences()
        return Preferences(
            name = prefs.getString("name", null) ?: d.name,
            language = option("language", d.language),
            source = option("source", d.source),
            timeout = prefs.getInt("timeout", d.timeout).takeIf { it in 3..30 } ?: d.timeout,
            fallback = prefs.getBoolean("fallback", d.fallback),
            music = prefs.getString("music", null) ?: d.music,
            mode = option("mode", d.mode),
            wake = prefs.getString("wake", null) ?: d.wake,
            respond = prefs.getBoolean("respond", d.respond),
            beep = prefs.getBoolean("beep", d.beep),
            feedback = prefs.getBoolean("feedback", d.feedback),
            calls = option("calls", d.calls),
            verifySpeaker = prefs.getBoolean("verify", d.verifySpeaker),
            diagnosticLogging = prefs.getBoolean("logging", d.diagnosticLogging)
        )
    }

    fun save(context: Context, value: Preferences): Boolean {
        val state = State(context.lockState(), Access.GRANTED, Capability.AVAILABLE)
        if (Policy.authorize(Action.SETTINGS, state) != Decision.ALLOWED) return false
        prefs.edit {
            putString("name", value.name).putString("language", value.language.name)
            .putString("source", value.source.name).putInt("timeout", value.timeout)
            .putBoolean("fallback", value.fallback).putString("music", value.music)
            .putString("mode", value.mode.name).putString("wake", value.wake)
            .putBoolean("respond", value.respond).putBoolean("beep", value.beep)
            .putBoolean("feedback", value.feedback).putString("calls", value.calls.name)
            .putBoolean("verify", value.verifySpeaker).putBoolean("logging", value.diagnosticLogging)
        }
        current.value = value
        return true
    }
}
