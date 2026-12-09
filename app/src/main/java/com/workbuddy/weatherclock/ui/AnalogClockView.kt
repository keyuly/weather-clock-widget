package com.workbuddy.weatherclock.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import java.util.Calendar

/** Lightweight analogue dial, repainted once per second while attached. */
class AnalogClockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val calendar = Calendar.getInstance()
    private val ticker = object : Runnable {
        override fun run() {
            invalidate()
            postDelayed(this, 1000L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(ticker)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        calendar.timeInMillis = System.currentTimeMillis()
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) / 2f - 8f
        if (r <= 0f) return

        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, r, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.parseColor("#FFDDDDDD")
        canvas.drawCircle(cx, cy, r, paint)

        for (i in 0 until 60) {
            val a = Math.toRadians((i * 6 - 90).toDouble())
            val major = i % 5 == 0
            val inner = r - if (major) 13f else 7f
            paint.strokeWidth = if (major) 3f else 1.4f
            paint.color = if (major) Color.parseColor("#FF333333") else Color.parseColor("#FFBBBBBB")
            canvas.drawLine(
                cx + inner * cos(a).toFloat(), cy + inner * sin(a).toFloat(),
                cx + (r - 4f) * cos(a).toFloat(), cy + (r - 4f) * sin(a).toFloat(),
                paint
            )
        }

        val hour = calendar.get(Calendar.HOUR) % 12
        val minute = calendar.get(Calendar.MINUTE)
        val second = calendar.get(Calendar.SECOND)
        drawHand(canvas, cx, cy, (hour + minute / 60f) * 30f - 90f, r * 0.50f, 6.5f, "#FF111111")
        drawHand(canvas, cx, cy, (minute + second / 60f) * 6f - 90f, r * 0.70f, 4.5f, "#FF111111")
        drawHand(canvas, cx, cy, second * 6f - 90f, r * 0.80f, 2f, "#FFF2650C")

        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#FFF2650C")
        canvas.drawCircle(cx, cy, 4.5f, paint)
    }

    private fun drawHand(
        canvas: Canvas, cx: Float, cy: Float,
        angleDeg: Float, length: Float, thickness: Float, color: String
    ) {
        val a = Math.toRadians(angleDeg.toDouble())
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = thickness
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.parseColor(color)
        canvas.drawLine(
            cx, cy,
            cx + length * cos(a).toFloat(), cy + length * sin(a).toFloat(),
            paint
        )
    }
}
