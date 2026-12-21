package com.example.committeemanager.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** A rounded bar split into a paid (green) and pending (red) part. */
class SplitProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val paidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2FBF71.toInt() }
    private val pendingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = StackedBarChartView.PENDING_COLOR }
    private val clip = Path()
    private val rect = RectF()

    /** Paid share between 0 and 1. */
    var fraction: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = height / 2f
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        clip.reset()
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        val split = width * fraction
        canvas.drawRect(0f, 0f, split, height.toFloat(), paidPaint)
        canvas.drawRect(split, 0f, width.toFloat(), height.toFloat(), pendingPaint)
        canvas.restore()
    }
}
