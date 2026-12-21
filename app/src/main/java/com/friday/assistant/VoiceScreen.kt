package com.friday.assistant

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.friday.assistant.domain.*
import com.friday.assistant.platform.Snapshot
import com.friday.assistant.speech.*

@Composable
internal fun VoiceScreen(vm: DashboardModel, data: Snapshot, prefs: Preferences, model: Model,
                         lab: LabState, testing: Boolean, control: (Control) -> Unit, access: () -> Unit) {
    val text by vm.typed.collectAsStateWithLifecycle()
    val analyzed by vm.analyzed.collectAsStateWithLifecycle()
    Text("Voice Lab", style = MaterialTheme.typography.headlineMedium)
    Note("Speak one phrase. Processing begins when you stop or reach the time limit.")
    val problem = when {
        testing -> "Stop the diagnostic microphone test first."
        !data.hasMic -> "Microphone unsupported"
        !data.mic -> "Microphone permission required"
        prefs.bluetoothRequired && !data.hasBluetooth -> "Bluetooth unsupported"
        prefs.bluetoothRequired && !data.bluetooth -> "Bluetooth permission required"
        else -> null
    }
    Section("Speech input") {
        Reading("Microphone", problem ?: "Access granted")
        Reading("Whisper Tiny", model.label)
        Reading("Language / source", "${prefs.language.label} / ${prefs.source.label}")
        if (problem != null && !testing) TextButton(access) { Text("Review access") }
        Reading("State", lab.phase.label)
        LinearProgressIndicator(progress = { lab.mic.level }, modifier = Modifier.fillMaxWidth()
            .semantics { contentDescription = "Microphone level" })
        Reading(if (lab.capturing) "Active route" else "Last route", lab.mic.route)
        Reading("Duration", "${lab.mic.seconds} s / ${prefs.timeout} s")
        if (lab.mic.message != "Idle") Note(lab.mic.message)
        if (lab.timedOut) Note("Time limit reached")
        if (!lab.busy) {
            Button({ vm.lab.start(prefs) }, Modifier.fillMaxWidth().heightIn(min = 48.dp),
                enabled = model == Model.READY && problem == null) { Text("Start Listening") }
        } else {
            if (lab.capturing) Button(vm.lab::finish, Modifier.fillMaxWidth(),
                enabled = lab.phase == Phase.LISTENING) { Text("Stop and Process") }
            TextButton({ vm.lab.cancel() }) { Text("Cancel session") }
        }
        LabFeedback(model, lab)
        if (lab.result != null) {
            TextButton({ control(Control.COPY) }) { Text("Copy Text") }
            Note("Copy sends this result to the system clipboard. Clear Text only clears FRIDAY.")
        }
        TextButton(vm::clear) { Text("Clear Text") }
    }
    Section("Try typed text") {
        OutlinedTextField(text, {
            vm.typed.value = it.take(500)
            vm.analyzed.value = null
        }, Modifier.fillMaxWidth().testTag("sentence"), label = { Text("Type or paste a sentence") },
            maxLines = 5)
        Button({ vm.analyzed.value = text }, enabled = text.isNotBlank()) { Text("Analyze Text") }
        analyzed?.let { PreviewDetails(it) }
    }
    Section("Recognition settings") {
        RecognitionOptions(prefs, !lab.busy, vm::store)
        Note("Auto detects a language for each segment. Mixed speech may appear in Tamil script.")
    }
    Section("Offline model") {
        ModelReadings(model, lab)
        OutlinedButton({ vm.lab.start(prefs, checkOnly = true) },
            enabled = model == Model.READY && !lab.busy && !testing) { Text("Test model loading") }
        Note("Bundled with FRIDAY. Reinstall the verified APK if the model is missing or damaged.")
    }
}

@Composable
internal fun LabFeedback(model: Model, lab: LabState) {
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (model != Model.READY) Note(when (model) {
            Model.CHECKING -> "Verifying model integrity…"
            Model.UNSUPPORTED -> "This build requires ARM64."
            else -> "${model.label}. Reinstall the verified APK."
        })
        if (lab.phase == Phase.LOADING || lab.phase == Phase.PROCESSING) {
            Text(lab.phase.label, color = cyan)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        lab.error?.let { Text(it, color = amber) }
        if (lab.initMs != null) Reading("Model initialization", "${lab.initMs} ms")
        if (lab.inferenceMs != null) Reading("Recognition time", "${lab.inferenceMs} ms")
        lab.result?.let { result ->
            Text("Final text", color = muted)
            Text(result.text, style = MaterialTheme.typography.titleLarge)
            result.detected?.let { Reading("Detected language", it) }
            PreviewDetails(result.text)
        }
    }
}

@Composable
private fun PreviewDetails(sentence: String) {
    val preview = remember(sentence) { CommandPreview.analyze(sentence) }
    Reading("Normalized", preview.normalized.ifBlank { "Empty" })
    Text(preview.intent.name, color = cyan, style = MaterialTheme.typography.titleMedium)
    preview.application?.let { Reading("Application", it) }
    if (preview.intent == PreviewIntent.UNKNOWN) Note("Unknown, ambiguous or unsupported phrase")
    Note("Diagnostic mode — no action executed.")
}

@Composable
internal fun ModelReadings(model: Model, lab: LabState) {
    Reading("Engine", "whisper.cpp 1.9.6")
    Reading("Model", "Tiny Q5_1 • 32.15 MB")
    Reading("Integrity", if (model == Model.READY) "SHA-256 verified" else model.label)
    Reading("Language", "Multilingual")
    Reading("Input", "16 kHz mono")
    Reading("Processing", "One segment")
    lab.initMs?.let { Reading("Last load", "$it ms") }
    lab.inferenceMs?.let { Reading("Last inference", "$it ms") }
}

@Composable
internal fun RecognitionOptions(prefs: Preferences, enabled: Boolean, save: (Preferences) -> Unit) {
    Text("Language")
    Choices(Language.entries.map { it.label }, prefs.language.label, enabled) { value ->
        save(prefs.copy(language = Language.entries.first { it.label == value }))
    }
    Text("Microphone")
    Choices(Source.entries.map { it.label }, prefs.source.label, enabled) { value ->
        save(prefs.copy(source = Source.entries.first { it.label == value }))
    }
    Text("Recording limit in seconds")
    Choices(listOf("5", "10", "15", "30"), prefs.timeout.toString(), enabled) {
        save(prefs.copy(timeout = it.toInt()))
    }
    Toggle("Allow phone fallback", prefs.fallback, enabled) { save(prefs.copy(fallback = it)) }
}
