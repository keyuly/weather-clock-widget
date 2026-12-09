package com.workbuddy.weatherclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.workbuddy.weatherclock.R
import com.workbuddy.weatherclock.data.LocationNameResolver
import com.workbuddy.weatherclock.data.Prefs
import com.workbuddy.weatherclock.data.StepStore
import com.workbuddy.weatherclock.ui.LaunchRouterActivity
import com.workbuddy.weatherclock.util.LaunchPlan
import com.workbuddy.weatherclock.util.LunarUtil
import com.workbuddy.weatherclock.util.MediaIcons
import com.workbuddy.weatherclock.util.StepsUtil
import com.workbuddy.weatherclock.util.WeatherCode
import java.util.Date

object WidgetUpdater {

    // Render slightly larger than the on-screen icon: ImageButton uses fitCenter,
    // so the bitmap is only ever scaled down, never up => no blur on any density.
    private const val PLAY_ICON_DP = 46
    private const val SIDE_ICON_DP = 36

    fun updateAll(ctx: Context) {
        val manager = AppWidgetManager.getInstance(ctx)
        val ids = manager.getAppWidgetIds(ComponentName(ctx, WeatherClockWidget::class.java))
        if (ids.isEmpty()) return
        val views = buildViews(ctx)
        manager.updateAppWidget(ids, views)
    }

    fun buildViews(ctx: Context): RemoteViews {
        val views = RemoteViews(ctx.packageName, R.layout.widget)
        val now = Date()

        views.setTextViewText(R.id.tv_date, LunarUtil.dateLine(now))
        views.setTextViewText(R.id.tv_time, LunarUtil.timeLine(now))
        val lunarLines = LunarUtil.ganZhiLine(now).split("\n", limit = 2)
        views.setTextViewText(R.id.tv_lunar, lunarLines.getOrNull(0).orEmpty())
        views.setTextViewText(R.id.tv_lunar_day, lunarLines.getOrNull(1).orEmpty())

        views.setTextViewText(R.id.tv_city, LocationNameResolver.displayCity(ctx))
        views.setTextViewText(R.id.tv_weather, Prefs.getWeatherLine(ctx))
        views.setTextViewText(R.id.tv_temp, Prefs.getTempText(ctx))
        views.setImageViewResource(R.id.iv_weather, WeatherCode.iconRes(Prefs.getWeatherIcon(ctx)))

        val steps = StepStore.steps(ctx)
        val goal = Prefs.getGoal(ctx)
        val percent = if (goal > 0) steps * 100 / goal else 0
        val stepsColorRes = if (StepsUtil.isAchieved(steps, goal)) R.color.steps_green else R.color.steps_pending
        views.setTextColor(R.id.tv_steps, ctx.resources.getColor(stepsColorRes, null))
        views.setTextViewText(R.id.tv_goal, "目标${goal} · ${percent}%")
        views.setTextViewText(R.id.tv_steps, steps.toString())

        val playing = Prefs.isPlaying(ctx)
        // Rendered bitmaps instead of vector resources: MIUI caches widget vector
        // drawables, which made the play/pause icon stick to its old state.
        views.setImageViewBitmap(
            R.id.btn_back15,
            MediaIcons.bitmap(ctx, MediaIcons.Kind.REWIND_15, SIDE_ICON_DP)
        )
        views.setImageViewBitmap(
            R.id.btn_play,
            MediaIcons.bitmap(
                ctx,
                if (playing) MediaIcons.Kind.PAUSE else MediaIcons.Kind.PLAY,
                PLAY_ICON_DP
            )
        )
        views.setImageViewBitmap(
            R.id.btn_forward15,
            MediaIcons.bitmap(ctx, MediaIcons.Kind.FORWARD_15, SIDE_ICON_DP)
        )
        views.setImageViewBitmap(R.id.btn_prev, MediaIcons.bitmap(ctx, MediaIcons.Kind.PREVIOUS, SIDE_ICON_DP))
        views.setImageViewBitmap(R.id.btn_next, MediaIcons.bitmap(ctx, MediaIcons.Kind.NEXT, SIDE_ICON_DP))

        views.setOnClickPendingIntent(R.id.btn_back15, actionIntent(ctx, WeatherClockWidget.ACTION_BACK_15))
        views.setOnClickPendingIntent(R.id.btn_prev, actionIntent(ctx, WeatherClockWidget.ACTION_PREV))
        views.setOnClickPendingIntent(R.id.btn_play, actionIntent(ctx, WeatherClockWidget.ACTION_PLAY))
        views.setOnClickPendingIntent(R.id.btn_next, actionIntent(ctx, WeatherClockWidget.ACTION_NEXT))
        views.setOnClickPendingIntent(R.id.btn_forward15, actionIntent(ctx, WeatherClockWidget.ACTION_FORWARD_15))

        // Tapping date / time / weather opens the ROM's own calendar / clock / weather
        // app, the same destination as the stock system widget. A transparent router
        // resolves the target on tap; if no system app exists, it falls back to our
        // built-in detail panels.
        views.setOnClickPendingIntent(R.id.tv_time, launchIntent(ctx, LaunchPlan.Target.CLOCK))
        views.setOnClickPendingIntent(R.id.tv_date, launchIntent(ctx, LaunchPlan.Target.CALENDAR))
        val weatherIntent = launchIntent(ctx, LaunchPlan.Target.WEATHER)
        intArrayOf(R.id.box_weather, R.id.iv_weather, R.id.tv_city, R.id.tv_weather, R.id.tv_temp)
            .forEach { views.setOnClickPendingIntent(it, weatherIntent) }
        return views
    }

    private fun actionIntent(ctx: Context, action: String): PendingIntent {
        val intent = Intent(ctx, WeatherClockWidget::class.java).apply { this.action = action }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(ctx, action.hashCode(), intent, flags)
    }

    private fun launchIntent(ctx: Context, target: LaunchPlan.Target): PendingIntent {
        val intent = Intent(ctx, LaunchRouterActivity::class.java).apply {
            putExtra(LaunchPlan.EXTRA_TARGET, LaunchPlan.key(target))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        // All three taps now share one Activity class and differ only by extra.
        // Distinct request codes are mandatory, otherwise FLAG_UPDATE_CURRENT
        // makes the three PendingIntents overwrite each other's extras.
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(ctx, 0x7100 + target.ordinal, intent, flags)
    }
}
