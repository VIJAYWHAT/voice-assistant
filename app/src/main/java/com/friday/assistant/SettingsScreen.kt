package com.friday.assistant

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.friday.assistant.domain.*

@Composable
internal fun SettingsScreen(prefs: Preferences, save: (Preferences) -> Unit, clear: () -> Unit) {
    Text("Settings", style = MaterialTheme.typography.headlineMedium)
    Section("Voice Lab defaults") {
        var name by remember(prefs.name) { mutableStateOf(prefs.name) }
        OutlinedTextField(name, { name = it.take(32) }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Assistant display name") })
        if (name != prefs.name) TextButton({ save(prefs.copy(name = name.trim())) },
            enabled = name.isNotBlank()) { Text("Save name") }
        RecognitionOptions(prefs, true, save)
        Note("Changes apply to the next session. Auto prefers an available Bluetooth headset.")
    }
    Section("Future preferences") {
        Note("Saved for later modules. These choices do not enable listening, calls, playback or identity checks.")
        Text("Preferred mode")
        Choices(Mode.entries.map { it.name }, prefs.mode.name) { save(prefs.copy(mode = Mode.valueOf(it))) }
        Text("Wake phrase")
        Choices(listOf("Hey Friday", "Hi Friday"), prefs.wake) { save(prefs.copy(wake = it)) }
        Toggle("Respond to wake phrase", prefs.respond) { save(prefs.copy(respond = it)) }
        Toggle("Beep", prefs.beep) { save(prefs.copy(beep = it)) }
        Toggle("Audio feedback", prefs.feedback) { save(prefs.copy(feedback = it)) }
        Text("Incoming calls")
        Choices(listOf("Wake word", "Direct"), if (prefs.calls == CallMode.Direct) "Direct" else "Wake word") {
            save(prefs.copy(calls = if (it == "Direct") CallMode.Direct else CallMode.WakeWord))
        }
        Toggle("Voice verification", prefs.verifySpeaker) { save(prefs.copy(verifySpeaker = it)) }
        Text("Preferred music app")
        Choices(listOf("Spotify", "YouTube Music", "System default"), prefs.music) {
            save(prefs.copy(music = it))
        }
        Toggle("Diagnostic logging", prefs.diagnosticLogging) { save(prefs.copy(diagnosticLogging = it)) }
    }
    Section("Privacy") {
        Reading("Transcript storage", "Off • unavailable")
        Note("FRIDAY has no internet permission. It keeps audio and text in memory only. Your keyboard and clipboard are managed separately by Android.")
        OutlinedButton(clear) { Text("Clear Voice Lab session") }
        Note("Whisper and whisper.cpp • MIT licenses included in the APK.")
    }
}

@Composable
internal fun Toggle(label: String, value: Boolean, enabled: Boolean = true, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .toggleable(value, enabled = enabled, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, onCheckedChange = null, enabled = enabled)
    }
}
