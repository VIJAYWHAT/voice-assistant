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
import com.friday.assistant.speech.Segment
import com.friday.assistant.domain.Source
import kotlinx.coroutines.sync.Mutex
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

private fun Context.checkAccess(audio: AudioManager, bluetooth: Boolean, foregroundService: Boolean) {
    if (!granted(RECORD_AUDIO) || (foregroundService && !notificationsReady()) ||
        (bluetooth && !granted(BLUETOOTH_CONNECT))) {
        throw Interrupted("Permission or notification access changed")
    }
    if (audio.mode != AudioManager.MODE_NORMAL) throw Interrupted("Call or communication mode detected")
    if (audio.isMicrophoneMute) throw Interrupted("Microphone muted or disabled")
}

private const val RATE = 16000

internal class MicOwner {
    private val lock = Mutex()
    val busy get() = lock.isLocked
    suspend fun run(block: suspend () -> Unit) {
        if (!lock.tryLock()) throw Interrupted("Microphone busy. Stop the current session first.")
        try { block() } finally { lock.unlock() }
    }
}

internal val microphone = MicOwner()

internal suspend fun Context.capture(
    source: Source, segment: Segment? = null, fallback: Boolean = true,
    emit: suspend (MicStatus) -> Unit
) = microphone.run {
    readInput(source, segment, fallback, emit)
}

@SuppressLint("MissingPermission") // Permission checked here and throughout capture.
private suspend fun Context.readInput(
    source: Source, segment: Segment?, fallback: Boolean, emit: suspend (MicStatus) -> Unit
) {
    val audio = getSystemService(AudioManager::class.java) ?: throw Interrupted("No audio service")
    val power = getSystemService(PowerManager::class.java)
    val bluetooth = source == Source.BLUETOOTH ||
        (source == Source.AUTO && granted(BLUETOOTH_CONNECT) &&
            audio.availableCommunicationDevices.any { it.wirelessMic })
    if (source == Source.AUTO && !bluetooth && !fallback)
        throw Interrupted("Bluetooth microphone unavailable. Enable phone fallback or choose Phone.")
    checkAccess(audio, bluetooth, segment == null)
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
        val target = if (bluetooth) audio.availableCommunicationDevices.firstOrNull { it.wirelessMic } else null
        if (bluetooth && target != null) requested = audio.setCommunicationDevice(target)
        val inputs = audio.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val preferred = if (bluetooth) inputs.firstOrNull { it.wirelessMic } else
            inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
        if (preferred != null) record.setPreferredDevice(preferred)
        if (bluetooth && !fallback && target == null && preferred == null)
            throw Interrupted("Bluetooth microphone unavailable")
        checkAccess(audio, bluetooth, segment == null)
        record.startRecording()
        val start = SystemClock.elapsedRealtime()
        var lastRead = start
        var lastCheck = start - 500
        var signal = false
        var observed = false
        var fellBack = false
        var lockedSignal = false
        var screenOffSignal = false
        var confirmed = !bluetooth || fallback
        while (currentCoroutineContext().isActive && segment?.finish?.get() != true && segment?.full != true) {
            val now = SystemClock.elapsedRealtime()
            if (segment != null && now - start >= segment.samples.size / 16) break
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
            signal = signal || peak > 0
            if (now - lastCheck >= 100) {
                lastCheck = now
                checkAccess(audio, bluetooth, segment == null)
                if (record.activeRecordingConfiguration?.isClientSilenced == true) {
                    throw Interrupted("Android silenced capture")
                }
                val routes = if (Build.VERSION.SDK_INT >= 36) record.routedDevices
                    else listOfNotNull(record.routedDevice)
                val wireless = routes.any { it.wirelessMic }
                if (bluetooth && !fallback && !wireless && (observed || now - start > 2200)) {
                    throw Interrupted("Bluetooth input lost or unavailable. Phone fallback is off.")
                }
                confirmed = !bluetooth || fallback || wireless
                observed = observed || wireless
                if (peak > 0) {
                    lockedSignal = lockedSignal || lockState() == Lock.LOCKED
                    screenOffSignal = screenOffSignal || power?.isInteractive == false
                }
                if (bluetooth && fallback && !fellBack && !wireless &&
                    (observed || now - start >= (if (segment == null) 30000 else 2200))) {
                    if (requested) audio.clearCommunicationDevice()
                    requested = false
                    record.setPreferredDevice(audio.getDevices(AudioManager.GET_DEVICES_INPUTS)
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC })
                    fellBack = true
                }
                val detail = when {
                    wireless -> "Bluetooth input observed"
                    fellBack -> "Fallback requested • check route"
                    bluetooth -> "Bluetooth unconfirmed • check route"
                    else -> "Phone requested • check route"
                }
                emit(MicStatus(true, if (signal) Capability.PASSED else Capability.UNTESTED,
                    if (signal) detail else "No signal yet • $detail",
                    routes.joinToString { it.label() }.ifEmpty { "Unobservable" },
                    sqrt(peak / 32768f), (now - start) / 1000, observed,
                    lockedSignal, screenOffSignal))
            }
            if (confirmed) segment?.append(samples, count)
            samples.fill(0)
            delay(30)
        }
        checkAccess(audio, bluetooth, segment == null)
        if (record.activeRecordingConfiguration?.isClientSilenced == true)
            throw Interrupted("Android silenced capture")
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
