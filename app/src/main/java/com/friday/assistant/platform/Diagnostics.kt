package com.friday.assistant.platform

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.RECORD_AUDIO
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import com.friday.assistant.domain.*

fun Context.granted(permission: String) =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

fun Context.lockState(): Lock = when (getSystemService(KeyguardManager::class.java)?.isDeviceLocked) {
    true -> Lock.LOCKED
    false -> Lock.UNLOCKED
    null -> Lock.UNKNOWN
}

const val MIC_CHANNEL = "mic_test"
fun Context.notificationsReady(): Boolean {
    val manager = getSystemService(NotificationManager::class.java) ?: return false
    return granted(POST_NOTIFICATIONS) && manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(MIC_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
}

val AudioDeviceInfo.wirelessMic: Boolean
    get() = type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || type == AudioDeviceInfo.TYPE_BLE_HEADSET

fun AudioDeviceInfo.label() = when (type) {
    AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Phone mic"
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth SCO"
    AudioDeviceInfo.TYPE_BLE_HEADSET -> "Bluetooth LE"
    AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headset"
    AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "USB audio"
    else -> "Input type $type"
} + " #$id"

data class Snapshot(
    val mic: Boolean,
    val bluetooth: Boolean,
    val notifications: Boolean,
    val listener: Boolean,
    val inputs: String,
    val headset: String,
    val system: List<Pair<String, String>>,
    val sessionStatus: String,
    val sessions: List<Session>,
    val channelBlocked: Boolean,
    val hasMic: Boolean,
    val hasBluetooth: Boolean
)

interface Diagnostics {
    fun read(): Snapshot
    fun dispatch(session: Session, action: Action): String
}

class AndroidDiagnostics(private val context: Context) : Diagnostics {
    private val media = MediaProbe(context)
    private val roles = context.getSystemService(RoleManager::class.java)
    private fun role(name: String) = runCatching {
        when {
            roles == null || !roles.isRoleAvailable(name) -> Capability.UNSUPPORTED
            roles.isRoleHeld(name) -> Capability.AVAILABLE
            else -> Capability.ROLE
        }
    }.getOrDefault(Capability.UNTESTED).label

    @SuppressLint("MissingPermission") // The runtime check precedes both profile queries.
    private fun headset(): String {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?: return Capability.UNSUPPORTED.label
        if (!context.granted(BLUETOOTH_CONNECT)) return Capability.PERMISSION.label
        if (!adapter.isEnabled) return "Bluetooth off"
        val profiles = listOf(BluetoothProfile.HEADSET, BluetoothProfile.LE_AUDIO)
        return if (profiles.any { adapter.getProfileConnectionState(it) == android.bluetooth.BluetoothAdapter.STATE_CONNECTED })
            "Connected • input unconfirmed" else "No connected headset profile"
    }

    override fun read(): Snapshot = with(context) {
        val listener = runCatching { media.authorized() }.getOrDefault(false)
        val sessions = if (listener) runCatching { media.sessions() }.getOrNull() else null
        val sessionStatus = when {
            !listener -> Capability.PERMISSION.label
            sessions == null -> "Failed • check listener access"
            sessions.isEmpty() -> "No active sessions"
            else -> "Available • ${sessions.size}"
        }
        val inputs = runCatching {
            getSystemService(AudioManager::class.java)?.getDevices(AudioManager.GET_DEVICES_INPUTS)
                ?.joinToString("\n") { it.label() }?.ifEmpty { "None reported" }
        }.getOrNull() ?: Capability.UNTESTED.label
        val admin = getSystemService(DevicePolicyManager::class.java)
        val system = listOf(
            "Device" to "${Build.MANUFACTURER} · ${Build.MODEL}",
            "Android" to "${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}",
            "Lock state" to lockState().name.lowercase().replaceFirstChar(Char::uppercase),
            "Default dialer" to role(RoleManager.ROLE_DIALER),
            "Default assistant" to role(RoleManager.ROLE_ASSISTANT),
            "Device admin" to when {
                admin == null -> Capability.UNSUPPORTED.label
                admin.activeAdmins.orEmpty().any { it.packageName == packageName } -> "Active"
                else -> "Inactive"
            }
        )
        Snapshot(granted(RECORD_AUDIO), granted(BLUETOOTH_CONNECT), notificationsReady(),
            listener, inputs, runCatching { headset() }.getOrDefault("Failed"), system, sessionStatus,
            sessions.orEmpty(),
            getSystemService(NotificationManager::class.java)?.getNotificationChannel(MIC_CHANNEL)
                ?.importance == NotificationManager.IMPORTANCE_NONE,
            packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE),
            getSystemService(BluetoothManager::class.java)?.adapter != null)
    }

    override fun dispatch(session: Session, action: Action) = media.send(session, action)
}
