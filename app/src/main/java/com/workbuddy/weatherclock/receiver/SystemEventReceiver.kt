package com.workbuddy.weatherclock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.workbuddy.weatherclock.data.Prefs
import com.workbuddy.weatherclock.service.StepCounterService
import com.workbuddy.weatherclock.widget.RefreshManager

class SystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                TickReceiver.schedule(context)
                if (Prefs.isStepServiceEnabled(context)) StepCounterService.start(context)
            }
        }
        RefreshManager.refresh(context)
    }
}
