package com.workbuddy.weatherclock.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.workbuddy.weatherclock.R
import kotlin.math.cos
import kotlin.math.sin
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

    enum class Kind { REWIND_15, PREVIOUS, PLAY, PAUSE, NEXT, FORWARD_15 }

    private const val VIEWPORT = 24f

    fun bitmap(ctx: Context, kind: Kind, sizeDp: Int): Bitmap {
        val density = ctx.resources.displayMetrics.density
        val sizePx = (sizeDp * density).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = sizePx / VIEWPORT
        canvas.scale(scale, scale)

        val color = ctx.resources.getColor(R.color.button_icon, ctx.theme)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            isFilterBitmap = true
            this.color = color
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            this.color = color
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            textAlign = Paint.Align.CENTER
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            this.color = color
        }

        when (kind) {
            Kind.PLAY -> {
                val path = Path().apply {
                    moveTo(5.8f, 3.4f)
                    lineTo(20.6f, 12f)
                    lineTo(5.8f, 20.6f)
                    close()
                }
                canvas.drawPath(path, fill)
            }

            Kind.PAUSE -> {
                canvas.drawRoundRect(RectF(4.8f, 3.4f, 9.6f, 20.6f), 1.3f, 1.3f, fill)
                canvas.drawRoundRect(RectF(14.4f, 3.4f, 19.2f, 20.6f), 1.3f, 1.3f, fill)
            }

            Kind.PREVIOUS -> {
                canvas.drawRoundRect(RectF(3.4f, 4.6f, 6.4f, 19.4f), 1.3f, 1.3f, fill)
                val path = Path().apply {
                    moveTo(19.6f, 4.6f)
                    lineTo(19.6f, 19.4f)
                    lineTo(8.6f, 12f)
                    close()
                }
                canvas.drawPath(path, fill)
            }

            Kind.NEXT -> {
                val path = Path().apply {
                    moveTo(4.4f, 4.6f)
                    lineTo(15.4f, 12f)
                    lineTo(4.4f, 19.4f)
                    close()
                }
                canvas.drawPath(path, fill)
                canvas.drawRoundRect(RectF(17.6f, 4.6f, 20.6f, 19.4f), 1.3f, 1.3f, fill)
            }

            Kind.REWIND_15 -> drawSeek(canvas, fill, stroke, text, forward = false)
            Kind.FORWARD_15 -> drawSeek(canvas, fill, stroke, text, forward = true)
        }
        return bitmap
    }

    /** Circular arrow with "15" in the middle; mirrored for the forward variant. */
    private fun drawSeek(canvas: Canvas, fill: Paint, stroke: Paint, text: Paint, forward: Boolean) {
        val cx = VIEWPORT / 2f
        val cy = VIEWPORT / 2f

        canvas.save()
        if (forward) canvas.scale(-1f, 1f, cx, cy)

        val oval = RectF(3.4f, 3.4f, 20.6f, 20.6f)
        canvas.drawArc(oval, 138f, 264f, false, stroke)

        val angle = Math.toRadians(138.0)
        val r = 8.6f
        val px = cx + r * cos(angle).toFloat()
        val py = cy + r * sin(angle).toFloat()
        val arrow = Path().apply {
            moveTo(px - 1.9f, py - 1.5f)
            lineTo(px + 2.1f, py - 0.2f)
            lineTo(px - 0.4f, py + 2.5f)
            close()
        }
        canvas.drawPath(arrow, fill)
        canvas.restore()

        // Mirroring the canvas would mirror the digits too, so draw them afterwards.
        val fm = text.fontMetrics
        canvas.drawText("15", cx, cy - (fm.ascent + fm.descent) / 2f + 1.0f, text)
    }
}
