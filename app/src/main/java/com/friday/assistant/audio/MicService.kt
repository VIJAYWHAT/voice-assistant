package com.friday.assistant.audio

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.RECORD_AUDIO
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import com.friday.assistant.MainActivity
import com.friday.assistant.R
import com.friday.assistant.domain.Capability
import com.friday.assistant.domain.Source
import com.friday.assistant.platform.MIC_CHANNEL
import com.friday.assistant.platform.granted
import com.friday.assistant.platform.notificationsReady
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class MicService : Service() {
    companion object {
        private const val STOP = "stop"
        private const val BLUETOOTH = "bluetooth"
        private val status = MutableStateFlow(MicStatus())
        val state = status.asStateFlow()

        fun start(context: Context, bluetooth: Boolean) {
            if (status.value.running) return
            if (microphone.busy) {
                fail("Microphone busy. Stop Voice Lab first.")
                return
            }
            // Recheck immediately before the start. A dashboard snapshot may be stale.
            if (!context.granted(RECORD_AUDIO) || !context.notificationsReady() ||
                (bluetooth && !context.granted(BLUETOOTH_CONNECT))) {
                fail("Access missing • refresh and allow microphone and notifications")
                return
            }
            try {
                // Narrow the while-in-use race. Android still makes the final check.
                check(context is MainActivity && context.lifecycle.currentState ==
                    androidx.lifecycle.Lifecycle.State.RESUMED)
                checkNotNull(context.startForegroundService(Intent(context, MicService::class.java)
                    .putExtra(BLUETOOTH, bluetooth)))
            } catch (_: RuntimeException) {
                fail("Start restricted • open FRIDAY and check permissions")
            }
        }

        private fun fail(message: String) {
            status.update { it.copy(result = Capability.FAILED, message = message, level = 0f) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    override fun onBind(intent: Intent?) = null

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java)!!.createNotificationChannel(
            NotificationChannel(MIC_CHANNEL, "Microphone test", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 1,
            Intent(this, MicService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, MIC_CHANNEL)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("FRIDAY • microphone active")
            .setContentText("Testing input locally. No audio saved.")
            .setOngoing(true)
            .setContentIntent(open)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(Notification.Action.Builder(null, "Stop test", stop).build())
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        // Every startForegroundService call must be answered by startForeground before the
        // service stops, including a duplicate start, or Android crashes the app.
        try {
            startForeground(41, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } catch (_: RuntimeException) {
            fail("Foreground start denied • check access and start while visible")
            stopSelf()
            return START_NOT_STICKY
        }
        if (job != null) return START_NOT_STICKY
        if (!notificationsReady()) {
            fail("Notifications blocked • allow them so Stop stays visible")
            stopSelf()
            return START_NOT_STICKY
        }
        status.value = MicStatus(running = true, message = "Starting microphone")
        val wireless = intent.getBooleanExtra(BLUETOOTH, false)
        job = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // Publish on the main thread so a late sample cannot overwrite the
                    // stopped state written by onDestroy. Cancelled launches never run.
                    capture(if (wireless) Source.BLUETOOTH else Source.PHONE) { update ->
                        withContext(Dispatchers.Main.immediate) { status.value = update }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (issue: Interrupted) {
                fail(issue.reason)
            } catch (_: Exception) {
                fail("Capture unavailable • check microphone and audio route")
            } finally {
                // Skip when onDestroy cancelled the scope, so a stale stop cannot hit a restart.
                if (isActive) stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        status.update {
            it.copy(running = false, level = 0f,
                message = if (it.result == Capability.FAILED) it.message else "Stopped")
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
