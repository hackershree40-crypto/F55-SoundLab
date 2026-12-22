package com.f55.soundlab.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

class ResponseCurveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var bands = FloatArray(31) { 0f }
    private var eqEnabled = true

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#242933")
        strokeWidth = 1.5f
        style = Paint.Style.STROKE
    }

    private val zeroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3D4555")
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        strokeWidth = 4.5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#667085")
        textSize = 24f
    }

    private val linePath = Path()
    private val fillPath = Path()

    fun setBands(values: FloatArray, enabled: Boolean) {
        bands = values.copyOf()
        eqEnabled = enabled
        linePaint.color = if (enabled) Color.parseColor("#00E5FF") else Color.parseColor("#667085")
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val padTop = 20f
        val padBottom = 34f
        val usableH = h - padTop - padBottom
        val midY = padTop + usableH / 2f

        // Horizontal dB grid lines (+15, +7.5, 0, -7.5, -15)
        for (i in 0..4) {
            val y = padTop + (usableH * i / 4f)
            canvas.drawLine(0f, y, w, y, if (i == 2) zeroPaint else gridPaint)
        }

        // Frequency markers
        canvas.drawText("20Hz", 8f, h - 8f, textPaint)
        canvas.drawText("100Hz", w * 0.22f, h - 8f, textPaint)
        canvas.drawText("1kHz", w * 0.50f, h - 8f, textPaint)
        canvas.drawText("8kHz", w * 0.78f, h - 8f, textPaint)
        canvas.drawText("20k", w - 48f, h - 8f, textPaint)

        // Smooth cubic curve
        linePath.reset()
        fillPath.reset()
        val count = bands.size
        if (count < 2) return

        val ptsX = FloatArray(count)
        val ptsY = FloatArray(count)
        for (i in 0 until count) {
            ptsX[i] = (i.toFloat() / (count - 1)) * w
            val norm = bands[i].coerceIn(-15f, 15f) / 15f
            ptsY[i] = midY - norm * (usableH / 2f)
        }

        linePath.moveTo(ptsX[0], ptsY[0])
        fillPath.moveTo(ptsX[0], midY)
        fillPath.lineTo(ptsX[0], ptsY[0])

        for (i in 0 until count - 1) {
            val cx = (ptsX[i] + ptsX[i + 1]) / 2f
            linePath.cubicTo(cx, ptsY[i], cx, ptsY[i + 1], ptsX[i + 1], ptsY[i + 1])
            fillPath.cubicTo(cx, ptsY[i], cx, ptsY[i + 1], ptsX[i + 1], ptsY[i + 1])
        }

        fillPath.lineTo(ptsX[count - 1], midY)
        fillPath.close()

        val topColor = if (eqEnabled) Color.argb(85, 0, 229, 255) else Color.argb(35, 102, 112, 133)
        fillPaint.shader = LinearGradient(
            0f, padTop, 0f, midY + usableH / 2f,
            topColor, Color.TRANSPARENT, Shader.TileMode.CLAMP
        )

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)
    }
}
