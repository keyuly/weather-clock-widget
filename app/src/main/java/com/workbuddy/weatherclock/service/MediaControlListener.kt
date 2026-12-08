package com.workbuddy.weatherclock.service

import android.annotation.SuppressLint
import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.workbuddy.weatherclock.data.Prefs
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
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refreshSessions()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refreshSessions()

    @SuppressLint("MissingPermission")
    private fun refreshSessions() {
        try {
            val manager = sessionManager ?: return
            val component = ComponentName(this, MediaControlListener::class.java)
            val sessions = manager.getActiveSessions(component)
            val active = sessions.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: sessions.firstOrNull()

            unregisterCallback()
            currentController = active
            bind(active)
            if (active != null) {
                val callback = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        val playing = state?.state == PlaybackState.STATE_PLAYING
                        Prefs.setPlaying(applicationContext, playing)
                        RefreshManager.updateWidgetOnly(applicationContext)
                    }
                }
                active.registerCallback(callback)
                registeredCallback = callback
            }
            val playing = active?.playbackState?.state == PlaybackState.STATE_PLAYING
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

        @JvmStatic
        fun previous() {
            controllerRef?.transportControls?.skipToPrevious()
        }

        @JvmStatic
        fun next() {
            controllerRef?.transportControls?.skipToNext()
        }

        @JvmStatic
        fun playPause(playing: Boolean) {
            val controls = controllerRef?.transportControls ?: return
            if (playing) controls.pause() else controls.play()
        }
    }
}
