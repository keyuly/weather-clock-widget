package com.workbuddy.weatherclock.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.workbuddy.weatherclock.widget.RefreshManager

class TickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        RefreshManager.refresh(context)
    }

    companion object {
        private const val REQUEST_CODE = 100

        fun schedule(ctx: Context) {
            val alarm = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pi = PendingIntent.getBroadcast(
                ctx,
                REQUEST_CODE,
                Intent(ctx, TickReceiver::class.java),
                flags
            )
            alarm.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 60_000L,
                60_000L,
                pi
            )
        }

        fun cancel(ctx: Context) {
            val alarm = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pi = PendingIntent.getBroadcast(
                ctx,
                REQUEST_CODE,
                Intent(ctx, TickReceiver::class.java),
                flags
            )
            alarm.cancel(pi)
        }
    }
}
