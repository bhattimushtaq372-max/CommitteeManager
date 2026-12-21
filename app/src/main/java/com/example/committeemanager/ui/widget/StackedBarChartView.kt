package com.example.committeemanager.ui.widget

import com.example.committeemanager.utils.themeColor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.committeemanager.R
import com.example.committeemanager.ui.reports.MonthBar

/** Vertical bars: paid amount (green) at the bottom, pending (red) stacked on top. */
class StackedBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val paidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAID_COLOR }
    private val pendingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PENDING_COLOR }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.themeColor(R.attr.appBorder) }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_label)
        textSize = 11f * resources.displayMetrics.scaledDensity
        textAlign = Paint.Align.CENTER
    }
    private val barPath = Path()
    private val rect = RectF()

    private var bars: List<MonthBar> = emptyList()

    fun setBars(newBars: List<MonthBar>) {
        bars = newBars
        contentDescription = newBars.joinToString { "${it.label}: ${it.paid} of ${it.total}" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty()) return

        val labelSpace = labelPaint.textSize + 10f * density
        val chartBottom = height - paddingBottom - labelSpace
        val chartTop = paddingTop.toFloat()
        val chartHeight = chartBottom - chartTop
        val slot = (width - paddingLeft - paddingRight).toFloat() / bars.size
        val barWidth = minOf(slot * 0.62f, 36f * density)
        val radius = minOf(6f * density, barWidth / 2f)
        val maxTotal = bars.maxOf { it.total }.coerceAtLeast(1L)

        bars.forEachIndexed { index, bar ->
            val centerX = paddingLeft + slot * index + slot / 2f
            val left = centerX - barWidth / 2f
            val right = centerX + barWidth / 2f

            if (bar.total <= 0L) {
                rect.set(left, chartBottom - 6f * density, right, chartBottom)
                canvas.drawRoundRect(rect, radius, radius, emptyPaint)
            } else {
                val fullTop = chartBottom - chartHeight * (bar.total.toFloat() / maxTotal)
                val paidTop = chartBottom - chartHeight * (bar.paid.toFloat() / maxTotal)

                // Clip to one rounded-top bar so both segments share the shape.
                barPath.reset()
                rect.set(left, fullTop, right, chartBottom)
                barPath.addRoundRect(
                    rect,
                    floatArrayOf(radius, radius, radius, radius, 2f * density, 2f * density, 2f * density, 2f * density),
                    Path.Direction.CW,
                )
                canvas.save()
                canvas.clipPath(barPath)
                canvas.drawRect(left, fullTop, right, paidTop, pendingPaint)
                canvas.drawRect(left, paidTop, right, chartBottom, paidPaint)
                canvas.restore()
            }

            canvas.drawText(bar.label, centerX, height - paddingBottom - 2f * density, labelPaint)
        }
    }

    companion object {
        const val PAID_COLOR = 0xFF15875A.toInt()
        const val PENDING_COLOR = 0xFFF2726F.toInt()
    }
}
