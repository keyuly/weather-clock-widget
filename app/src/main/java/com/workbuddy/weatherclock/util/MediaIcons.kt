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
                    moveTo(5.8f, 3.4f)
                    lineTo(20.6f, 12f)
                    lineTo(5.8f, 20.6f)
                    close()
                }
                canvas.drawPath(path, paint)
            }

            Kind.PAUSE -> {
                canvas.drawRoundRect(RectF(4.8f, 3.4f, 9.6f, 20.6f), 1.3f, 1.3f, paint)
                canvas.drawRoundRect(RectF(14.4f, 3.4f, 19.2f, 20.6f), 1.3f, 1.3f, paint)
            }

            Kind.PREVIOUS -> {
                canvas.drawRoundRect(RectF(3.4f, 4.6f, 6.4f, 19.4f), 1.3f, 1.3f, paint)
                val path = Path().apply {
                    moveTo(19.6f, 4.6f)
                    lineTo(19.6f, 19.4f)
                    lineTo(8.6f, 12f)
                    close()
                }
                canvas.drawPath(path, paint)
            }

            Kind.NEXT -> {
                val path = Path().apply {
                    moveTo(4.4f, 4.6f)
                    lineTo(15.4f, 12f)
                    lineTo(4.4f, 19.4f)
                    close()
                }
                canvas.drawPath(path, paint)
                canvas.drawRoundRect(RectF(17.6f, 4.6f, 20.6f, 19.4f), 1.3f, 1.3f, paint)
            }
        }
        return bitmap
    }
}
