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

private val cyan = Color(0xFF22D3EE)
private val muted = Color(0xFFA4B6C8)
private val ink = Color(0xFFE2E8F0)
private val night = Color(0xFF080F19)
private val panel = Color(0xFF102330)
private val border = Color(0xFF203A49)
private val amber = Color(0xFFFFCA80)
private val shape = RoundedCornerShape(18.dp)

@Composable
fun Dashboard(
    data: Snapshot?, mic: MicStatus, feedback: String, refresh: () -> Unit,
    send: (Session, Action) -> Unit, control: (Control) -> Unit
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(primary = cyan, onPrimary = night,
        background = night, onBackground = ink, surface = panel, onSurface = ink)) {
        Surface(Modifier.fillMaxSize(), color = night) {
            Column(Modifier.safeDrawingPadding().widthIn(max = 640.dp).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("FRIDAY", fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                        Text("Diagnostics  /  v${BuildConfig.VERSION_NAME}", color = muted, fontSize = 13.sp)
                    }
                    if (mic.running) {
                        Button({ control(Control.STOP) }, colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF9B96))) { Text("Stop test") }
                    } else {
                        OutlinedButton(refresh) { Text("Refresh") }
                    }
                }
                Row(Modifier.fillMaxWidth().clip(shape).background(panel).padding(4.dp)) {
                    listOf("Audio", "Device", "Media").forEachIndexed { index, title ->
                        val selected = page == index
                        TextButton({ page = index }, Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = if (selected) night else muted,
                                containerColor = if (selected) cyan else Color.Transparent)) {
                            Text(title, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (feedback.isNotEmpty()) Text(feedback, color = amber, fontSize = 14.sp)
                if (data == null) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else key(page) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (page) {
                            0 -> AudioPanel(data, mic, control)
                            1 -> {
                                Section("System snapshot") {
                                    data.system.forEach { (name, value) -> Reading(name, value) }
                                    Note("Roles and device admin require Android settings. FRIDAY does not request them in this build.")
                                    TextButton({ control(Control.ROLES) }) { Text("Default apps") }
                                    TextButton({ control(Control.ADMIN) }) { Text("Security settings") }
                                }
                                Section("Call diagnostics") {
                                    Reading("Native call control", Capability.UNSUPPORTED.label)
                                    Note("Blocked in this build: it requires a complete dialer (Module 05). Use your existing Phone app for all calls.")
                                    Reading("Third-party calls", "Not tested")
                                }
                            }
                            else -> MediaPanel(data, send, control)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioPanel(data: Snapshot, mic: MicStatus, control: (Control) -> Unit) {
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
            val ready = data.mic && data.notifications
            Button({ control(Control.PHONE) }, Modifier.fillMaxWidth(), enabled = ready) {
                Text("Start phone mic test")
            }
            OutlinedButton({ control(Control.HEADSET) }, Modifier.fillMaxWidth(),
                enabled = ready && data.bluetooth) { Text("Test Bluetooth mic") }
            Note(if (!ready) "Enable microphone and notifications below to start."
                else "Stop here or in the notification. Screen-off and locked capture are not yet verified on a device; check the signal flags afterward.")
        }
    }
    Section("Test access") {
        PermissionRow("Microphone", "Measure live levels in memory. No recording is saved.", data.mic) {
            control(Control.MIC)
        }
        PermissionRow("Notifications", "Keep the Stop control visible during capture.", data.notifications) {
            control(Control.NOTIFY)
        }
        PermissionRow("Bluetooth", "Check connected headset profiles for the optional earbud test.", data.bluetooth) {
            control(Control.BT)
        }
        TextButton({ control(Control.APP) }) { Text("App settings") }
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
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(shape).background(panel).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
        HorizontalDivider(color = border)
        content()
    }
}

@Composable
private fun Reading(label: String, value: String) {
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
private fun Note(value: String) = Text(value, fontSize = 14.sp, lineHeight = 20.sp, color = muted)

@Composable
private fun PermissionRow(title: String, why: String, granted: Boolean, request: () -> Unit) {
    Reading(title, if (granted) "Available" else "Permission required")
    if (!granted) {
        Note(why)
        OutlinedButton(request) { Text("Allow ${title.lowercase()}") }
    }
}
