package com.friday.assistant

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.friday.assistant.audio.MicStatus
import com.friday.assistant.domain.*
import com.friday.assistant.platform.Session
import com.friday.assistant.platform.Snapshot

internal val cyan = Color(0xFF22D3EE)
internal val muted = Color(0xFFA4B6C8)
internal val ink = Color(0xFFE2E8F0)
internal val night = Color(0xFF080F19)
internal val panel = Color(0xFF102330)
internal val border = Color(0xFF203A49)
internal val amber = Color(0xFFFFCA80)
internal val shape = RoundedCornerShape(18.dp)

@Composable
internal fun Dashboard(
    data: Snapshot, mic: MicStatus, lab: com.friday.assistant.speech.LabState,
    model: com.friday.assistant.speech.Model, refresh: () -> Unit,
    send: (Session, Action) -> Unit, control: (Control) -> Unit, access: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Diagnostics", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        TextButton(refresh) { Text("Refresh") }
    }
    Choices(listOf("Audio", "Device", "Media"), listOf("Audio", "Device", "Media")[tab]) {
        tab = listOf("Audio", "Device", "Media").indexOf(it)
    }
    when (tab) {
        0 -> {
            AudioPanel(data, mic, lab.busy, control)
            Section("Test access") {
                Reading("Microphone", if (data.mic) "Granted" else "Permission required")
                Reading("Bluetooth", if (data.bluetooth) "Granted" else "Permission required")
                Reading("Notifications", if (data.notifications) "Available" else "Check access")
                TextButton(access) { Text("Manage permissions") }
            }
            Section("Speech diagnostics") {
                ModelReadings(model, lab)
                Reading("Recognition", lab.phase.label)
                Note("Offline • no network permission. No saved recordings or transcripts.")
            }
        }
        1 -> {
            Section("System snapshot") {
                data.system.forEach { (name, value) -> Reading(name, value) }
                Reading("Application", "FRIDAY ${BuildConfig.VERSION_NAME}")
                Note("Roles and admin require Android settings. FRIDAY does not request them.")
                TextButton({ control(Control.ROLES) }) { Text("Default apps") }
                TextButton({ control(Control.ADMIN) }) { Text("Security settings") }
            }
            Section("Call diagnostics") {
                Reading("Native call control", Capability.UNSUPPORTED.label)
                Note("Blocked until Module 04 delivers a qualified dialer. Use your existing Phone app.")
                Reading("Third-party calls", "Not tested")
            }
        }
        else -> MediaPanel(data, send, control)
    }
}
@Composable
private fun AudioPanel(data: Snapshot, mic: MicStatus, labBusy: Boolean, control: (Control) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(shape)
        .background(Brush.linearGradient(listOf(Color(0xFF113543), Color(0xFF0D1D30))))
        .border(1.dp, border, shape).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (mic.running) "●  MIC ACTIVE" else "○  MIC IDLE", Modifier.weight(1f),
                color = cyan, fontFamily = FontFamily.Monospace, letterSpacing = 2.sp)
            Text("${mic.seconds} s", color = muted, fontFamily = FontFamily.Monospace)
        }
        Canvas(Modifier.fillMaxWidth().height(34.dp)) {
            val step = size.width / 40
            repeat(40) { i ->
                val x = (i + .5f) * step
                drawLine(if (i < mic.level * 40) cyan else Color(0xFF285062),
                    Offset(x, 3f), Offset(x, size.height - 3f), step * .52f, StrokeCap.Round)
            }
        }
        Reading("Foreground service", if (mic.running) "Running" else "Stopped")
        Reading(if (mic.running) "Active input" else "Last input", mic.route)
        Reading("Signal test", mic.result.label)
        if (mic.wirelessObserved) Reading("Bluetooth route", "Observed")
        if (mic.lockedSignal) Reading("Locked signal", "Observed")
        if (mic.screenOffSignal) Reading("Noninteractive signal", "Observed")
        Text(mic.message, color = if (mic.result == Capability.FAILED) amber else muted, fontSize = 14.sp)
        if (!mic.running) {
            val ready = data.hasMic && data.mic && data.notifications && !labBusy
            Button({ control(Control.PHONE) }, Modifier.fillMaxWidth(), enabled = ready) {
                Text("Start phone mic test")
            }
            OutlinedButton({ control(Control.HEADSET) }, Modifier.fillMaxWidth(),
                enabled = ready && data.bluetooth && data.hasBluetooth) { Text("Test Bluetooth mic") }
            Note(if (labBusy) "Finish Voice Lab first." else if (!ready) "Check microphone and notification access in Permissions."
                else "Stop here or in the notification. Screen-off and locked capture are not yet verified on a device; check the signal flags afterward.")
        }
    }
    Section("Audio devices") {
        Reading("Headset profile", data.headset)
        Reading("Available inputs", data.inputs)
        Note("Use Refresh after connecting or removing a device. Confirm the actual route during a test.")
    }
}

@Composable
private fun MediaPanel(data: Snapshot, send: (Session, Action) -> Unit, control: (Control) -> Unit) {
    Section("Media sessions") {
        Reading("Notification listener", if (data.listener) "Available" else "Permission required")
        Note("Android grants broad notification access. FRIDAY only checks media sessions and ignores notification content.")
        OutlinedButton({ control(Control.LISTENER) }) { Text("Listener settings") }
        Reading("Sessions", data.sessionStatus)
        Note("Start playback in your player, then refresh. Buttons send real requests to that session.")
    }
    data.sessions.forEach { session ->
        Section(session.app) {
            Reading("Playback", session.playback)
            if (session.commands.isEmpty()) Note("No supported transport actions advertised.")
            session.commands.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { action ->
                        OutlinedButton({ send(session, action) }) {
                            Text(action.name.lowercase().replaceFirstChar(Char::uppercase))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(shape).background(panel).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
        HorizontalDivider(color = border)
        content()
    }
}

@Composable
internal fun Reading(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), fontSize = 14.sp, color = muted)
        Text(value, Modifier.weight(1.12f), fontSize = 14.sp, textAlign = TextAlign.End,
            color = when (value) {
                "Available", "Passed", "Running" -> cyan
                "Failed", "Permission required", "Role required" -> amber
                else -> ink
            })
    }
}

@Composable
internal fun Note(value: String) = Text(value, fontSize = 14.sp, lineHeight = 20.sp, color = muted)
