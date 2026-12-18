package com.friday.assistant.platform

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import com.friday.assistant.domain.*

/** A binding identity for MediaSessionManager. No notification callbacks or content queries. */
class SessionListener : NotificationListenerService()

data class Session(
    val token: MediaSession.Token,
    val app: String,
    val playback: String,
    val commands: List<Action>
)

class MediaProbe(private val context: Context) {
    private val listener = ComponentName(context, SessionListener::class.java)

    fun authorized() = context.getSystemService(NotificationManager::class.java)
        ?.isNotificationListenerAccessGranted(listener) == true

    private fun controllers(): List<MediaController> {
        check(authorized())
        return checkNotNull(context.getSystemService(MediaSessionManager::class.java))
            .getActiveSessions(listener)
    }

    fun sessions() = controllers().map { controller ->
        val playback = controller.playbackState
        Session(controller.sessionToken, controller.packageName, playback.describe(), playback.commands())
    }

    fun send(session: Session, action: Action): String = try {
        val controller = controllers().single { it.sessionToken == session.token && it.packageName == session.app }
        val playback = controller.playbackState
        val current = State(
            lock = context.lockState(),
            permission = if (authorized()) Access.GRANTED else Access.MISSING,
            capability = if (action in playback.commands()) Capability.AVAILABLE else Capability.UNSUPPORTED,
            media = playback.media()
        )
        check(Policy.authorize(action, current) == Decision.ALLOWED)
        with(controller.transportControls) {
            when (action) {
                Action.PLAY, Action.RESUME -> play()
                Action.PAUSE -> pause()
                Action.NEXT -> skipToNext()
                Action.PREVIOUS -> skipToPrevious()
                else -> error("Unsupported")
            }
        }
        "Request sent. Refresh to verify playback."
    } catch (_: RuntimeException) {
        "Blocked or session changed. Refresh and check access."
    }
}

private fun PlaybackState?.media() = when (this?.state) {
    PlaybackState.STATE_STOPPED -> Media.INACTIVE
    PlaybackState.STATE_PLAYING -> Media.PLAYING
    PlaybackState.STATE_PAUSED -> Media.PAUSED
    else -> Media.UNKNOWN
}

private fun PlaybackState?.describe() = when (this?.state) {
    PlaybackState.STATE_BUFFERING -> "Buffering"
    PlaybackState.STATE_CONNECTING -> "Connecting"
    PlaybackState.STATE_ERROR -> "Error"
    PlaybackState.STATE_STOPPED -> "Stopped"
    PlaybackState.STATE_PLAYING -> "Playing"
    PlaybackState.STATE_PAUSED -> "Paused"
    else -> "Unknown or transitioning"
}

private fun PlaybackState?.commands() = buildList {
    val flags = this@commands?.actions ?: 0L
    if (flags and PlaybackState.ACTION_PLAY != 0L) {
        add(if (media() == Media.PAUSED) Action.RESUME else Action.PLAY)
    }
    if (flags and PlaybackState.ACTION_PAUSE != 0L) add(Action.PAUSE)
    if (flags and PlaybackState.ACTION_SKIP_TO_NEXT != 0L) add(Action.NEXT)
    if (flags and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L) add(Action.PREVIOUS)
}
