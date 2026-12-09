package com.workbuddy.weatherclock.util

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.workbuddy.weatherclock.R
import com.workbuddy.weatherclock.receiver.PinResultReceiver
import com.workbuddy.weatherclock.widget.WeatherClockWidget

/**
 * Adds the widget to the home screen across as many launchers as possible.
 *
 * `AppWidgetManager.requestPinAppWidget` is optional for launchers. Stock Android
 * and Samsung implement it, but MIUI / HyperOS frequently report support, return
 * true and then show nothing at all. So we never trust the return value alone:
 * we wait for the real pin callback (or an actually added widget id) and fall
 * back to the ROM's widget picker plus an in-app guide when nothing happens.
 */
object WidgetAddHelper {

    const val ACTION_PIN_RESULT = "com.workbuddy.weatherclock.action.WIDGET_PIN_RESULT"

    private const val PREFS = "widget_add"
    private const val KEY_PENDING = "pin_pending"
    private const val PIN_TIMEOUT_MS = 3500L
    private const val HOST_ID = 0x5743
    private const val PIN_REQUEST_CODE = 71

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Called by PinResultReceiver when the launcher confirms the pin. */
    fun onPinSuccess(ctx: Context) {
        prefs(ctx).edit().putBoolean(KEY_PENDING, false).apply()
        Toast.makeText(ctx, R.string.widget_pin_success, Toast.LENGTH_SHORT).show()
        com.workbuddy.weatherclock.widget.RefreshManager.refresh(ctx)
    }

    /** Entry point for the "one click add" button. Always produces visible feedback. */
    fun add(activity: Activity) {
        val manager = AppWidgetManager.getInstance(activity)
        val provider = ComponentName(activity, WeatherClockWidget::class.java)

        var pinSent = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                if (manager.isRequestPinAppWidgetSupported) {
                    val callback = PendingIntent.getBroadcast(
                        activity,
                        PIN_REQUEST_CODE,
                        Intent(activity, PinResultReceiver::class.java).setAction(ACTION_PIN_RESULT),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    pinSent = manager.requestPinAppWidget(provider, null, callback)
                }
            } catch (_: Throwable) {
                pinSent = false
            }
        }

        if (!pinSent) {
            fallback(activity, R.string.widget_pin_failed)
            return
        }

        // The launcher claims it will show a confirmation. Verify it actually did.
        prefs(activity).edit().putBoolean(KEY_PENDING, true).apply()
        Toast.makeText(activity, R.string.widget_pin_requested, Toast.LENGTH_SHORT).show()
        Handler(Looper.getMainLooper()).postDelayed({
            if (activity.isFinishing || activity.isDestroyed) return@postDelayed
            if (!prefs(activity).getBoolean(KEY_PENDING, false)) return@postDelayed
            prefs(activity).edit().putBoolean(KEY_PENDING, false).apply()

            // Some ROMs add the widget but never fire the callback. Treat that as success.
            val added = try {
                AppWidgetManager.getInstance(activity).getAppWidgetIds(provider).isNotEmpty()
            } catch (_: Throwable) {
                false
            }
            if (added) {
                onPinSuccess(activity)
                return@postDelayed
            }
            fallback(activity, R.string.widget_pin_no_response)
        }, PIN_TIMEOUT_MS)
    }

    private fun fallback(activity: Activity, messageRes: Int) {
        openWidgetPicker(activity)
        // Show the guide whether or not a picker was opened: if one did open, this
        // dialog is waiting underneath with the manual steps when the user returns.
        showGuide(activity, messageRes)
    }

    /**
     * Tries the ROM's widget picker then the AOSP picker. Returns true only if a
     * real picker activity was launched (never counts "go to home screen").
     */
    fun openWidgetPicker(activity: Activity): Boolean {
        for (intent in pickerIntents(activity)) {
            try {
                if (intent.resolveActivity(activity.packageManager) == null) continue
                activity.startActivity(intent)
                return true
            } catch (_: Throwable) {
                // try the next candidate
            }
        }
        return false
    }

    private fun pickerIntents(activity: Activity): List<Intent> {
        val list = mutableListOf<Intent>()

        // Xiaomi / HyperOS "添加小部件" page. Standard Android widgets live under
        // "安卓小部件" here, which is why they are easy to miss in the main list.
        list.add(
            Intent().setComponent(
                ComponentName(
                    "com.miui.personalassistant",
                    "com.miui.personalassistant.picker.business.home.pages.PickerHomeActivity"
                )
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )

        // AOSP / most ROMs: system app widget picker.
        val widgetId = try {
            AppWidgetHost(activity, HOST_ID).allocateAppWidgetId()
        } catch (_: Throwable) {
            0
        }
        list.add(
            Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        return list
    }

    /** Manual instructions plus one-tap shortcuts, shown whenever automation cannot help. */
    fun showGuide(activity: Activity, messageRes: Int) {
        val body = activity.getString(messageRes) + "\n\n" +
            activity.getString(R.string.add_widget_guide_steps)
        val dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.add_widget_guide_title)
            .setMessage(body)
            .setPositiveButton(R.string.open_widget_picker) { _, _ ->
                if (!openWidgetPicker(activity)) {
                    Toast.makeText(activity, R.string.widget_picker_unavailable, Toast.LENGTH_LONG).show()
                    goHome(activity)
                }
            }
            .setNeutralButton(R.string.go_home) { _, _ -> goHome(activity) }
            .setNegativeButton(android.R.string.ok, null)
            .create()
        try {
            dialog.show()
        } catch (_: Throwable) {
            // Activity went away; nothing else to do.
        }
    }

    fun goHome(activity: Activity) {
        try {
            activity.startActivity(
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Throwable) {
            // nothing else we can do
        }
    }
}
