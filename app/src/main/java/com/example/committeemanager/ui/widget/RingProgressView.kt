package com.example.committeemanager.ui.widget

import com.example.committeemanager.utils.themeColor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.committeemanager.R

/** Circular progress ring: light track with a blue arc starting at 12 o'clock. */
class RingProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    /** 0–100. */
    var progress: Int = 0
        set(value) {
            field = value.coerceIn(0, 100)
            invalidate()
        }

    private val strokePx = 11f * resources.displayMetrics.density
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        color = context.themeColor(R.attr.ringTrack)
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        strokeCap = Paint.Cap.ROUND
    }
    private val oval = RectF()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val inset = strokePx / 2f
        val size = minOf(w, h).toFloat()
        val left = (w - size) / 2f
        val top = (h - size) / 2f
        oval.set(left + inset, top + inset, left + size - inset, top + size - inset)
        val arcStart = context.themeColor(R.attr.ringArcStart)
        val arcMid = context.themeColor(R.attr.ringArcMid)
        arcPaint.shader = SweepGradient(
            oval.centerX(), oval.centerY(),
            intArrayOf(arcStart, arcMid, arcStart),
            floatArrayOf(0f, 0.5f, 1f),
        )
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)
        if (progress <= 0) return
        canvas.save()
        canvas.rotate(-90f, oval.centerX(), oval.centerY())
        canvas.drawArc(oval, 0f, 360f * progress / 100f, false, arcPaint)
        canvas.restore()
    }
}
