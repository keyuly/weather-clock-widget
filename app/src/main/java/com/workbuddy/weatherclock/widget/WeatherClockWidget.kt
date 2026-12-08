package com.workbuddy.weatherclock.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.workbuddy.weatherclock.data.Prefs
import com.workbuddy.weatherclock.service.MediaControlListener

class WeatherClockWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        RefreshManager.refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PREV -> MediaControlListener.previous()
            ACTION_PLAY -> MediaControlListener.playPause(Prefs.isPlaying(context))
            ACTION_NEXT -> MediaControlListener.next()
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        com.workbuddy.weatherclock.receiver.TickReceiver.schedule(context)
    }

    override fun onDisabled(context: Context) {
        com.workbuddy.weatherclock.receiver.TickReceiver.cancel(context)
        super.onDisabled(context)
    }

    companion object {
        const val ACTION_PREV = "com.workbuddy.weatherclock.action.PREV"
        const val ACTION_PLAY = "com.workbuddy.weatherclock.action.PLAY"
        const val ACTION_NEXT = "com.workbuddy.weatherclock.action.NEXT"
    }
}
