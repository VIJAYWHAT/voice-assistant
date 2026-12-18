package com.friday.assistant.audio

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.RECORD_AUDIO
import android.annotation.SuppressLint
import android.content.Context
import android.media.*
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import com.friday.assistant.domain.Capability
import com.friday.assistant.domain.Lock
import com.friday.assistant.platform.*
import kotlinx.coroutines.*
import kotlin.math.abs
import kotlin.math.sqrt

data class MicStatus(
    val running: Boolean = false,
    val result: Capability = Capability.UNTESTED,
    val message: String = "Idle",
    val route: String = "Not tested",
    val level: Float = 0f,
    val seconds: Long = 0,
    val wirelessObserved: Boolean = false,
    val lockedSignal: Boolean = false,
    val screenOffSignal: Boolean = false
)

internal class Interrupted(val reason: String) : Exception()

private fun Context.checkAccess(audio: AudioManager, bluetooth: Boolean) {
    if (!granted(RECORD_AUDIO) || !notificationsReady() || (bluetooth && !granted(BLUETOOTH_CONNECT))) {
        throw Interrupted("Permission or notification access changed")
    }
    if (audio.mode != AudioManager.MODE_NORMAL) throw Interrupted("Call or communication mode detected")
    if (audio.isMicrophoneMute) throw Interrupted("Microphone muted or disabled")
}

private const val RATE = 16000

@SuppressLint("MissingPermission") // Permission checked here and throughout capture.
internal suspend fun Context.capture(bluetooth: Boolean, emit: (MicStatus) -> Unit) {
    val audio = getSystemService(AudioManager::class.java) ?: throw Interrupted("No audio service")
    val power = getSystemService(PowerManager::class.java)
    checkAccess(audio, bluetooth)
    val minimum = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
    if (minimum <= 0) throw Interrupted("16 kHz mono input unavailable")
    val samples = ShortArray(RATE / 20)
    val record = AudioRecord.Builder()
        .setAudioSource(MediaRecorder.AudioSource.MIC)
        .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
        .setBufferSizeInBytes(maxOf(minimum, samples.size * 4))
        .build()
    var requested = false
    try {
        if (record.state != AudioRecord.STATE_INITIALIZED) throw Interrupted("Could not initialize mic")
        val target = audio.availableCommunicationDevices.firstOrNull { it.wirelessMic }
        if (bluetooth && target != null) requested = audio.setCommunicationDevice(target)
        val inputs = audio.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val preferred = if (bluetooth) inputs.firstOrNull { it.wirelessMic } else
            inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
        if (preferred != null) record.setPreferredDevice(preferred)
        checkAccess(audio, bluetooth)
        record.startRecording()
        val start = SystemClock.elapsedRealtime()
        var lastRead = start
        var lastCheck = start - 500
        var signal = false
        var observed = false
        var fellBack = false
        var lockedSignal = false
        var screenOffSignal = false
        while (currentCoroutineContext().isActive) {
            val now = SystemClock.elapsedRealtime()
            if (audio.mode != AudioManager.MODE_NORMAL) throw Interrupted("Audio mode changed • test stopped")
            val count = record.read(samples, 0, samples.size, AudioRecord.READ_NON_BLOCKING)
            if (count < 0 || record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                throw Interrupted("Microphone interrupted ($count)")
            }
            if (count == 0) {
                if (now - lastRead > 2500) throw Interrupted("No audio frames received")
                delay(25)
                continue
            }
            lastRead = now
            var peak = 0
            for (i in 0 until count) peak = maxOf(peak, abs(samples[i].toInt()))
            samples.fill(0)
            signal = signal || peak > 0
            if (now - lastCheck >= 100) {
                lastCheck = now
                checkAccess(audio, bluetooth)
                if (record.activeRecordingConfiguration?.isClientSilenced == true) {
                    throw Interrupted("Android silenced capture")
                }
                val routes = if (Build.VERSION.SDK_INT >= 36) record.routedDevices
                    else listOfNotNull(record.routedDevice)
                val wireless = routes.any { it.wirelessMic }
                observed = observed || wireless
                if (peak > 0) {
                    lockedSignal = lockedSignal || lockState() == Lock.LOCKED
                    screenOffSignal = screenOffSignal || power?.isInteractive == false
                }
                if (bluetooth && !fellBack && !wireless && (observed || now - start >= 30000)) {
                    if (requested) audio.clearCommunicationDevice()
                    requested = false
                    record.setPreferredDevice(audio.getDevices(AudioManager.GET_DEVICES_INPUTS)
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC })
                    fellBack = true
                }
                val detail = when {
                    wireless -> "Bluetooth input observed"
                    fellBack -> "Fallback requested • check route"
                    bluetooth -> "Waiting for Bluetooth • check route"
                    else -> "Phone requested • check route"
                }
                emit(MicStatus(true, if (signal) Capability.PASSED else Capability.UNTESTED,
                    if (signal) detail else "No signal yet • $detail",
                    routes.joinToString { it.label() }.ifEmpty { "Unobservable" },
                    sqrt(peak / 32768f), (now - start) / 1000, observed,
                    lockedSignal, screenOffSignal))
            }
            delay(30)
        }
    } finally {
        samples.fill(0)
        try {
            if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
        } finally {
            try {
                record.release()
            } finally {
                if (requested) audio.clearCommunicationDevice()
            }
        }
    }
}
