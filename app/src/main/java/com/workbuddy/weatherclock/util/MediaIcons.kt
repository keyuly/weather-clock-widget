package com.workbuddy.weatherclock.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.workbuddy.weatherclock.R
import kotlin.math.roundToInt

/**
 * Renders the transport icons as anti-aliased bitmaps.
 *
 * Two reasons this exists instead of plain vector drawables:
 *  - A 24dp vector stretched into a 44dp button shows jagged edges on MIUI/HyperOS,
 *    which rasterises widget images into a bitmap cache.
 *  - `RemoteViews.setImageViewResource` is served from that same cache, so swapping
 *    play <-> pause often did not repaint. A freshly rendered bitmap always does.
 */
object MediaIcons {

    enum class Kind { PREVIOUS, PLAY, PAUSE, NEXT }

    private const val VIEWPORT = 24f

    fun bitmap(ctx: Context, kind: Kind, sizeDp: Int): Bitmap {
        val density = ctx.resources.displayMetrics.density
        val sizePx = (sizeDp * density).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = sizePx / VIEWPORT
        canvas.scale(scale, scale)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = true
            style = Paint.Style.FILL
            color = ctx.resources.getColor(R.color.button_icon, ctx.theme)
        }

        when (kind) {
            Kind.PLAY -> {
                val path = Path().apply {
                    moveTo(7f, 4f)
                    lineTo(20f, 12f)
                    lineTo(7f, 20f)
                    close()
                }
                canvas.drawPath(path, paint)
            }

            Kind.PAUSE -> {
                canvas.drawRoundRect(RectF(5.5f, 4f, 9.5f, 20f), 1.2f, 1.2f, paint)
                canvas.drawRoundRect(RectF(14.5f, 4f, 18.5f, 20f), 1.2f, 1.2f, paint)
            }

            Kind.PREVIOUS -> {
                canvas.drawRoundRect(RectF(4f, 5f, 6.8f, 19f), 1.2f, 1.2f, paint)
                val path = Path().apply {
                    moveTo(19f, 5f)
                    lineTo(19f, 19f)
                    lineTo(9f, 12f)
                    close()
                }
                canvas.drawPath(path, paint)
            }

            Kind.NEXT -> {
                val path = Path().apply {
                    moveTo(5f, 5f)
                    lineTo(15f, 12f)
                    lineTo(5f, 19f)
                    close()
                }
                canvas.drawPath(path, paint)
                canvas.drawRoundRect(RectF(17.2f, 5f, 20f, 19f), 1.2f, 1.2f, paint)
            }
        }
        return bitmap
    }
}
