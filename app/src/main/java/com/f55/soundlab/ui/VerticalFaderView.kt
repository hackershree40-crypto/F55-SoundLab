package com.f55.soundlab.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class VerticalFaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var minDb = -15f
    var maxDb = 15f
    var valueDb = 0f
        set(value) {
            field = value.coerceIn(minDb, maxDb)
            invalidate()
        }

    var onValueChanged: ((Float) -> Unit)? = null

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A2F3A")
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
    }

    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
    }

    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F5F7FA")
        style = Paint.Style.FILL
    }

    private val thumbRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    private val padV = 28f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val top = padV
        val bottom = height - padV
        val midY = (top + bottom) / 2f

        val ratio = (valueDb - minDb) / (maxDb - minDb)
        val thumbY = bottom - ratio * (bottom - top)

        canvas.drawLine(cx, top, cx, bottom, trackPaint)
        canvas.drawLine(cx, midY, cx, thumbY, activePaint)

        canvas.drawCircle(cx, thumbY, 16f, thumbPaint)
        canvas.drawCircle(cx, thumbY, 16f, thumbRingPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val top = padV
                val bottom = height - padV
                val frac = (1f - ((event.y - top) / (bottom - top))).coerceIn(0f, 1f)
                // Snap to 0.5 dB precision
                val raw = minDb + frac * (maxDb - minDb)
                val snapped = (kotlin.math.round(raw * 2f) / 2f)
                if (snapped != valueDb) {
                    valueDb = snapped
                    onValueChanged?.invoke(valueDb)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
