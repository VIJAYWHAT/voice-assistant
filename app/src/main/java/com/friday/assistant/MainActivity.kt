package com.friday.assistant

import android.Manifest.permission.*
import android.app.NotificationManager
import android.content.*
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import com.friday.assistant.audio.MicService
import com.friday.assistant.domain.*
import com.friday.assistant.platform.*

class MainActivity : ComponentActivity() {
    private val model by viewModels<DashboardModel>()
    private val request = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        model.notice(if (it) "" else "Access denied. Review Permissions or open App settings.")
        model.refresh()
    }
    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = model.refresh()
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = model.refresh()
    }

    override fun onResume() {
        super.onResume()
        // Remember grants inherited from 0.1.0, even if this version never showed a prompt.
        for (permission in listOf(RECORD_AUDIO, POST_NOTIFICATIONS, BLUETOOTH_CONNECT)) {
            if (granted(permission) && !model.settings.asked(permission)) model.settings.markAsked(permission)
        }
        model.lab.recheck(this)
        model.refresh()
        getSystemService(AudioManager::class.java)?.registerAudioDeviceCallback(devices, null)
    }

    override fun onPause() {
        getSystemService(AudioManager::class.java)?.unregisterAudioDeviceCallback(devices)
        super.onPause()
    }

    override fun onStop() {
        if (!isChangingConfigurations && model.lab.state.value.capturing) model.lab.cancel()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            android.app.NotificationChannel(MIC_CHANNEL, "Microphone test", NotificationManager.IMPORTANCE_LOW))
        setContent { FridayApp(model, ::authorization, ::control) }
    }

    private fun authorization(item: Control, supported: Boolean): GrantStatus {
        val permission = checkNotNull(item.permission)
        return grantStatus(supported, granted(permission), model.settings.asked(permission),
            shouldShowRequestPermissionRationale(permission))
    }

    private fun control(item: Control) {
        model.notice("")
        val permission = item.permission
        if (permission != null) {
            when (authorization(item, true)) {
                GrantStatus.GRANTED, GrantStatus.SETTINGS -> {
                    if (item == Control.NOTIFY) open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                    else control(Control.APP)
                }
                else -> {
                    model.settings.markAsked(permission)
                    request.launch(permission)
                }
            }
            return
        }
        when (item) {
            Control.PHONE, Control.HEADSET -> if (!model.lab.state.value.busy)
                MicService.start(this, item == Control.HEADSET)
            Control.STOP -> stopService(Intent(this, MicService::class.java))
            Control.APP -> open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)))
            Control.LISTENER -> open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            Control.ROLES -> open(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            Control.ADMIN -> open(Intent(Settings.ACTION_SECURITY_SETTINGS))
            Control.CHANNEL -> open(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName).putExtra(Settings.EXTRA_CHANNEL_ID, MIC_CHANNEL))
            Control.COPY -> {
                val text = model.lab.state.value.result?.text ?: return
                val clip = ClipData.newPlainText("FRIDAY", text)
                clip.description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
                getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
            }
            else -> Unit
        }
    }

    private fun open(intent: Intent) {
        try { startActivity(intent) }
        catch (_: RuntimeException) { model.notice("Settings unavailable. Open Android Settings manually.") }
    }
}

enum class Control(val permission: String? = null) {
    MIC(RECORD_AUDIO), BT(BLUETOOTH_CONNECT), NOTIFY(POST_NOTIFICATIONS),
    PHONE, HEADSET, STOP, APP, LISTENER, ROLES, ADMIN, CHANNEL, COPY
}
