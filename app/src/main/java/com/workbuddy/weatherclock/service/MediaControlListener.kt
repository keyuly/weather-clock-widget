package com.workbuddy.weatherclock.service

import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.workbuddy.weatherclock.data.Prefs
import com.workbuddy.weatherclock.util.MediaState
import com.workbuddy.weatherclock.util.SeekUtil
import com.workbuddy.weatherclock.widget.RefreshManager

class MediaControlListener : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var currentController: MediaController? = null
    private var registeredCallback: MediaController.Callback? = null

    override fun onCreate() {
        super.onCreate()
        sessionManager = getSystemService(MEDIA_SESSION_SERVICE) as? MediaSessionManager
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshSessions()
    }

    override fun onListenerDisconnected() {
        unregisterCallback()
        currentController = null
        bind(null)
        Prefs.setPlaying(applicationContext, false)
        RefreshManager.updateWidgetOnly(applicationContext)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refreshSessions()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refreshSessions()

    private fun refreshSessions() {
        try {
            val manager = sessionManager ?: return
            val component = ComponentName(this, MediaControlListener::class.java)
            val sessions = manager.getActiveSessions(component)
            val active = sessions.firstOrNull {
                MediaState.isPlaying(it.playbackState?.state)
            } ?: sessions.firstOrNull()

            if (active == null) {
                unregisterCallback()
                currentController = null
                bind(null)
                Prefs.setPlaying(applicationContext, false)
                RefreshManager.updateWidgetOnly(applicationContext)
                return
            }

            // Re-register only when the active session actually changed. The previous
            // version re-registered on every notification update, which dropped the
            // playback-state callback and made the play/pause icon go stale.
            if (active != currentController) {
                unregisterCallback()
                currentController = active
                bind(active)
                val callback = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        val playing = MediaState.isPlaying(state?.state)
                        Prefs.setPlaying(applicationContext, playing)
                        RefreshManager.updateWidgetOnly(applicationContext)
                    }
                }
                active.registerCallback(callback)
                registeredCallback = callback
            }

            val playing = MediaState.isPlaying(active.playbackState?.state)
            Prefs.setPlaying(applicationContext, playing)
            RefreshManager.updateWidgetOnly(applicationContext)
        } catch (_: SecurityException) {
            // Notification access has not been granted yet.
        } catch (_: Exception) {
            // A player may disappear while sessions are enumerated.
        }
    }

    private fun unregisterCallback() {
        val controller = currentController
        val callback = registeredCallback
        if (controller != null && callback != null) {
            try {
                controller.unregisterCallback(callback)
            } catch (_: Exception) {
                // Ignore.
            }
        }
        registeredCallback = null
    }

    companion object {
        @Volatile
        private var controllerRef: MediaController? = null

        @JvmStatic
        internal fun bind(controller: MediaController?) {
            controllerRef = controller
        }

        /**
         * Resolves the controller that should receive transport commands. The cached
         * reference is preferred, with the live session list as a fallback.
         */
        @JvmStatic
        fun resolveController(context: Context): MediaController? {
            controllerRef?.let { return it }
            return try {
                val manager = context.applicationContext
                    .getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                    ?: return null
                val component = ComponentName(
                    context.applicationContext,
                    MediaControlListener::class.java
                )
                val sessions = manager.getActiveSessions(component)
                sessions.firstOrNull { MediaState.isPlaying(it.playbackState?.state) }
                    ?: sessions.firstOrNull()
            } catch (_: Exception) {
                null
            }
        }

        @JvmStatic
        fun isControllerPlaying(controller: MediaController): Boolean =
            MediaState.isPlaying(controller.playbackState?.state)

        @JvmStatic
        fun previous(context: Context) {
            val controller = resolveController(context) ?: return
            try {
                controller.transportControls.skipToPrevious()
            } catch (_: Exception) {
                return
            }
            refreshPlayingState(context, controller)
        }

        @JvmStatic
        fun next(context: Context) {
            val controller = resolveController(context) ?: return
            try {
                controller.transportControls.skipToNext()
            } catch (_: Exception) {
                return
            }
            refreshPlayingState(context, controller)
        }

        /**
         * Toggles playback based on the live session state rather than a cached
         * preference, then repaints the widget immediately so the play/pause icon
         * always reflects the action that was just triggered.
         */
        @JvmStatic
        fun playPause(context: Context) {
            val controller = resolveController(context) ?: return
            val wasPlaying = MediaState.isPlaying(controller.playbackState?.state)
            try {
                if (wasPlaying) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
            } catch (_: Exception) {
                return
            }
            // Optimistic update; the session callback confirms the real state shortly after.
            Prefs.setPlaying(context, MediaState.toggled(wasPlaying))
            RefreshManager.updateWidgetOnly(context)
        }

        /**
         * Seek by a fixed amount (15s). Uses an absolute seekTo whenever the player
         * reports a position, compensating for the time elapsed since that snapshot.
         * Players that do not report a position fall back to rewind/fastForward.
         */
        @JvmStatic
        fun seekBy(context: Context, deltaMs: Long) {
            val controller = resolveController(context) ?: return
            try {
                val state = controller.playbackState
                val position = state?.position ?: -1L
                if (position >= 0L) {
                    val elapsed = if (state != null && MediaState.isPlaying(state.state)) {
                        (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime)
                            .coerceAtLeast(0L)
                    } else {
                        0L
                    }
                    controller.transportControls.seekTo(
                        SeekUtil.targetPosition(position, deltaMs, elapsed)
                    )
                } else if (deltaMs < 0) {
                    controller.transportControls.rewind()
                } else {
                    controller.transportControls.fastForward()
                }
            } catch (_: Exception) {
                return
            }
            refreshPlayingState(context, controller)
        }

        private fun refreshPlayingState(context: Context, controller: MediaController) {
            val playing = MediaState.isPlaying(controller.playbackState?.state)
            Prefs.setPlaying(context, playing)
            RefreshManager.updateWidgetOnly(context)
        }
    }
}
