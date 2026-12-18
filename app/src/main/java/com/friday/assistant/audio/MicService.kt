package com.friday.assistant.audio

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import com.friday.assistant.MainActivity
import com.friday.assistant.R
import com.friday.assistant.domain.Capability
import com.friday.assistant.platform.MIC_CHANNEL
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
            try {
                context.startForegroundService(Intent(context, MicService::class.java)
                    .putExtra(BLUETOOTH, bluetooth))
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
        if (job != null) return START_NOT_STICKY
        status.value = MicStatus()
        try {
            check(notificationsReady())
            startForeground(41, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } catch (_: RuntimeException) {
            fail("Foreground start denied • check access and start while visible")
            stopSelf()
            return START_NOT_STICKY
        }
        status.value = MicStatus(running = true, message = "Starting microphone")
        val wireless = intent.getBooleanExtra(BLUETOOTH, false)
        job = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    capture(wireless) { if (isActive) status.value = it }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (issue: Interrupted) {
                fail(issue.reason)
            } catch (_: Exception) {
                fail("Capture unavailable • check microphone and audio route")
            } finally {
                stopSelf()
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
