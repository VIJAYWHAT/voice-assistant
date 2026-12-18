package com.friday.assistant

import android.Manifest.permission.*
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.friday.assistant.audio.MicService
import com.friday.assistant.platform.granted

class MainActivity : ComponentActivity() {
    private val model by viewModels<DashboardModel>()
    private val request = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        model.notice(if (it) "" else "Access denied. You can retry or open App settings.")
        model.refresh()
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val snapshot by model.data.collectAsStateWithLifecycle()
            val feedback by model.message.collectAsStateWithLifecycle()
            val mic by MicService.state.collectAsStateWithLifecycle()
            Dashboard(snapshot, mic, feedback, model::refresh, model::send) { control ->
                model.notice("")
                when (control) {
                    Control.MIC -> request.launch(RECORD_AUDIO)
                    Control.BT -> request.launch(BLUETOOTH_CONNECT)
                    // A granted permission with blocked notifications or channel cannot be fixed
                    // by the runtime dialog, which would return immediately. Open app notifications.
                    Control.NOTIFY -> if (granted(POST_NOTIFICATIONS)) {
                        open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                    } else request.launch(POST_NOTIFICATIONS)
                    Control.PHONE, Control.HEADSET -> MicService.start(this, control == Control.HEADSET)
                    Control.STOP -> stopService(Intent(this, MicService::class.java))
                    Control.APP -> open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null)))
                    Control.LISTENER -> open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    Control.ROLES -> open(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                    Control.ADMIN -> open(Intent(Settings.ACTION_SECURITY_SETTINGS))
                }
            }
        }
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: RuntimeException) {
            model.notice("Settings unavailable. Open Android Settings manually.")
        }
    }
}

enum class Control { MIC, BT, NOTIFY, PHONE, HEADSET, STOP, APP, LISTENER, ROLES, ADMIN }
