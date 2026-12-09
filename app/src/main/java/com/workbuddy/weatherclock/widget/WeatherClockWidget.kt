package com.workbuddy.weatherclock.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.workbuddy.weatherclock.service.MediaControlListener
import com.workbuddy.weatherclock.util.SeekUtil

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
            ACTION_BACK_15 -> MediaControlListener.seekBy(context, -SeekUtil.SEEK_MS)
            ACTION_PREV -> MediaControlListener.previous(context)
            ACTION_PLAY -> MediaControlListener.playPause(context)
            ACTION_NEXT -> MediaControlListener.next(context)
            ACTION_FORWARD_15 -> MediaControlListener.seekBy(context, SeekUtil.SEEK_MS)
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
        const val ACTION_BACK_15 = "com.workbuddy.weatherclock.action.BACK_15"
        const val ACTION_PREV = "com.workbuddy.weatherclock.action.PREV"
        const val ACTION_PLAY = "com.workbuddy.weatherclock.action.PLAY"
        const val ACTION_NEXT = "com.workbuddy.weatherclock.action.NEXT"
        const val ACTION_FORWARD_15 = "com.workbuddy.weatherclock.action.FORWARD_15"
    }
}
