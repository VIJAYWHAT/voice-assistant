package com.friday.assistant

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.friday.assistant.domain.GrantStatus
import com.friday.assistant.platform.Snapshot

@Composable
internal fun AccessScreen(data: Snapshot, grant: (Control, Boolean) -> GrantStatus, control: (Control) -> Unit) {
    Text("Permissions", style = MaterialTheme.typography.headlineMedium)
    Note("Choose access separately. To revoke a grant, open App settings and select Permissions.")
    RuntimeAccess("Microphone", "Required for speech and audio tests. Audio is processed in memory.",
        grant(Control.MIC, data.hasMic)) { control(Control.MIC) }
    RuntimeAccess("Nearby devices", "Optional for phone input. Needed for Bluetooth headset diagnostics and selection.",
        grant(Control.BT, data.hasBluetooth)) { control(Control.BT) }
    RuntimeAccess("Notifications", "Required for the background test and its Stop control. Voice Lab stays in the foreground.",
        grant(Control.NOTIFY, true)) { control(Control.NOTIFY) }
    Section("Background microphone") {
        Reading("Test channel", when {
            data.channelBlocked -> "Channel blocked"
            !data.notifications -> "Notifications blocked"
            else -> "Available"
        })
        Reading("Foreground service", when {
            !data.hasMic -> "Unsupported"
            !data.mic || !data.notifications -> "Permission required"
            else -> "Eligible while visible"
        })
        Note("Optional diagnostic only. Start from Diagnostics. Android may still interrupt recording.")
        TextButton({ control(Control.CHANNEL) }) { Text("Channel settings") }
    }
    Section("Notification listener") {
        Reading("Media sessions", if (data.listener) "Granted" else "Special access required")
        Note("Optional. Android grants broad notification access. FRIDAY checks media sessions only. Turn access off here after testing.")
        TextButton({ control(Control.LISTENER) }) { Text("Listener settings") }
    }
    Section("System roles") {
        data.system.takeLast(3).forEach { (name, state) ->
            Reading(name, when (state) {
                "Role required" -> "Role not held"
                "Unsupported" -> if (name == "Device admin") "Unsupported" else "Role unavailable"
                "Available" -> "Role held"
                else -> state
            })
        }
        Note("Pending implementation. Dialer handles calls in Module 04. Assistant integration and device locking are future features. No role or admin grant is needed.")
        Note("Review or restore defaults in Android. Device administrators are managed in Security.")
        TextButton({ control(Control.ROLES) }) { Text("Review default apps") }
        TextButton({ control(Control.ADMIN) }) { Text("Security settings") }
    }
    TextButton({ control(Control.APP) }) { Text("App settings") }
}

@Composable
private fun RuntimeAccess(title: String, why: String, state: GrantStatus, request: () -> Unit) {
    Section(title) {
        Reading("Access", state.label)
        Note(why)
        if (state != GrantStatus.UNSUPPORTED) OutlinedButton(request) {
            Text(if (state == GrantStatus.GRANTED || state == GrantStatus.SETTINGS)
                "Open settings" else "Allow $title")
        }
    }
}
