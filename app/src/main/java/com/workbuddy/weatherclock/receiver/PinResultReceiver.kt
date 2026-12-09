package com.workbuddy.weatherclock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.workbuddy.weatherclock.util.WidgetAddHelper

/** Receives the launcher's "widget pinned" callback. */
class PinResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == WidgetAddHelper.ACTION_PIN_RESULT) {
            WidgetAddHelper.onPinSuccess(context)
        }
    }
}
