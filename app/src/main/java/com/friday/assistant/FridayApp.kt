package com.friday.assistant

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.friday.assistant.audio.*
import com.friday.assistant.domain.*
import com.friday.assistant.platform.Snapshot
import com.friday.assistant.speech.*
import kotlin.math.*

private enum class Page(val title: String, val short: String, val icon: String) {
    HOME("Home", "Home", "M3 10L12 3L21 10V21H15V14H9V21H3Z"),
    VOICE("Voice Lab", "Voice Lab", "M3 10V14M7 6V18M12 2V22M17 6V18M21 10V14"),
    ACCESS("Permissions", "Access", "M12 2L21 6V11Q20 18 12 22Q4 18 3 11V6ZM8 11L11 14L16 9"),
    TESTS("Diagnostics", "Tests", "M2 12H7L10 4L14 20L17 12H22"),
    SETTINGS("Settings", "Settings", "M3 6H9M13 6H21M3 18H12M16 18H21M3 12H5M9 12H21M9 4H13V8H9ZM5 10H9V14H5ZM12 16H16V20H12Z")
}

private val green = Color(0xFF65E5B1)

@Composable
internal fun FridayApp(vm: DashboardModel, grant: (Control, Boolean) -> GrantStatus, control: (Control) -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val feedback by vm.message.collectAsStateWithLifecycle()
    val mic by MicService.state.collectAsStateWithLifecycle()
    val lab by vm.lab.state.collectAsStateWithLifecycle()
    val model by vm.lab.model.collectAsStateWithLifecycle()
    val prefs by vm.settings.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    val screens = rememberSaveableStateHolder()
    val go: (Page) -> Unit = { page = it; vm.notice(""); vm.refresh() }
    BackHandler(page != Page.HOME) { go(Page.HOME) }
    MaterialTheme(colorScheme = darkColorScheme(primary = cyan, onPrimary = night,
        background = night, onBackground = ink, surface = panel, onSurface = ink,
        secondaryContainer = cyan, onSecondaryContainer = night, outline = Color(0xFF597689))) {
        Surface(Modifier.fillMaxSize(), color = night) {
            Column(Modifier.safeDrawingPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.widthIn(max = 660.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("FRIDAY", fontSize = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                        Text("v${BuildConfig.VERSION_NAME}   /   OFFLINE", fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace, color = green)
                    }
                    when {
                        mic.running -> StopButton("Stop test") { control(Control.STOP) }
                        lab.busy -> StopButton(if (lab.capturing) "Stop listening" else "Cancel") { vm.lab.cancel() }
                        else -> TextButton(vm::refresh) { Text("Refresh") }
                    }
                }
                if (feedback.isNotEmpty()) Text(feedback, Modifier.padding(horizontal = 20.dp), color = amber)
                val current = data
                Box(Modifier.widthIn(max = 660.dp).fillMaxWidth().weight(1f)) {
                    if (current == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else screens.SaveableStateProvider(page.name) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp, 8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            when (page) {
                                Page.HOME -> Home(current, prefs, model, lab, mic, go)
                                Page.VOICE -> VoiceScreen(vm, current, prefs, model, lab, mic.running, control) { go(Page.ACCESS) }
                                Page.ACCESS -> AccessScreen(current, grant, control)
                                Page.TESTS -> Dashboard(current, mic, lab, model, vm::refresh, vm::send, control) { go(Page.ACCESS) }
                                Page.SETTINGS -> SettingsScreen(prefs, vm::store, vm::clear)
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
                if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
                    HorizontalDivider(color = border)
                    Row(Modifier.fillMaxWidth().background(Color(0xFF0C1724)).padding(vertical = 6.dp)) {
                        for (item in Page.entries) {
                            val selected = item == page
                            val tint = if (selected) cyan else muted
                            Column(Modifier.weight(1f).clip(shape).testTag(item.title)
                                .selectable(selected, role = Role.Tab) { go(item) }
                                .padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                val path = remember(item) { PathParser().parsePathString(item.icon).toPath() }
                                Box(Modifier.clip(CircleShape).background(if (selected) border else Color.Transparent)
                                    .padding(14.dp, 5.dp)) {
                                    Canvas(Modifier.size(22.dp).semantics { contentDescription = item.title }) {
                                        val factor = size.width / 24
                                        drawContext.canvas.save()
                                        drawContext.canvas.scale(factor, factor)
                                        drawPath(path, tint, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                        drawContext.canvas.restore()
                                    }
                                }
                                if (LocalDensity.current.fontScale < 1.4f)
                                    Text(item.short, fontSize = 11.sp, lineHeight = 14.sp, color = tint)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StopButton(label: String, stop: () -> Unit) {
    Button(stop, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFAAA3))) { Text(label) }
}

@Composable
private fun Home(data: Snapshot, prefs: Preferences, model: Model, lab: LabState, mic: MicStatus,
                 go: (Page) -> Unit) {
    val active = mic.running || lab.capturing
    val status = when {
        mic.running -> "Mic test"
        lab.busy || lab.error != null -> lab.phase.label
        !data.hasMic -> "Unsupported"
        !data.mic || (prefs.bluetoothRequired && !data.bluetooth) -> "Permission required"
        model != Model.READY -> model.label
        else -> "Idle"
    }
    Column(Modifier.fillMaxWidth().clip(shape).background(Brush.verticalGradient(
        listOf(Color(0xFF0E2837), Color(0xFF0B1927)))).border(1.dp, border, shape).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("VOICE SYSTEM", color = muted, fontSize = 11.sp, letterSpacing = 2.sp)
            Text(if (active) "INPUT ON" else "MANUAL", color = cyan, fontSize = 11.sp, letterSpacing = 2.sp)
        }
        Dial(if (mic.running) mic.level else lab.mic.level)
        Text(status, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Note("Wake-word listening is off")
        Spacer(Modifier.height(14.dp))
        Button({ go(Page.VOICE) }, Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
            Text("Open Voice Lab", fontWeight = FontWeight.Bold)
        }
    }
    Section("Readiness") {
        Reading("Assistant", prefs.name)
        Reading("Preferred mode", "${prefs.mode} • future")
        Reading("Speech model", model.label)
        Reading("Microphone", if (!data.hasMic) "Unsupported" else if (data.mic) "Granted" else "Permission required")
        Reading("Bluetooth", data.headset)
        Reading("Active input", when {
            mic.running -> mic.route
            lab.capturing -> lab.mic.route
            else -> "Idle"
        })
        Reading("Access checks", "${listOf(data.mic, data.bluetooth, data.notifications).count { it }} / 3")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton({ go(Page.ACCESS) }, Modifier.weight(1f)) { Text("Permissions") }
            TextButton({ go(Page.TESTS) }, Modifier.weight(1f)) { Text("Diagnostics") }
        }
    }
}

@Composable
private fun Dial(level: Float) {
    Canvas(Modifier.size(154.dp)) {
        val radius = size.minDimension / 2
        drawCircle(Brush.radialGradient(listOf(cyan.copy(.2f), Color.Transparent), radius = radius))
        repeat(72) { i ->
            val angle = i * PI / 36
            val v = Offset(cos(angle).toFloat(), sin(angle).toFloat())
            drawLine(if (i % 6 == 0) cyan else Color(0xFF376173),
                center + v * radius * (if (i % 6 == 0) .79f else .85f), center + v * radius * .89f, 1.3.dp.toPx())
        }
        for (i in 0..2) drawArc(cyan, 120f * i - 30f, 83f, false,
            topLeft = center * .27f, size = size * .73f, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(cyan.copy(.3f), radius * (.56f + .09f * level), style = Stroke(1.dp.toPx()))
        listOf(.09f,.24f,.38f,.17f,.28f,.13f,.07f).forEachIndexed { index, height ->
            val pos = center + Offset((index - 3) * radius * .115f, 0f)
            val amplitude = Offset(0f, radius * height * (.78f + level * .45f))
            drawLine(cyan, pos - amplitude, pos + amplitude, 3.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
internal fun Choices(options: List<String>, selected: String, enabled: Boolean = true, choose: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        options.forEach { label ->
            FilterChip(selected == label, { choose(label) }, { Text(label) }, enabled = enabled)
        }
    }
}
