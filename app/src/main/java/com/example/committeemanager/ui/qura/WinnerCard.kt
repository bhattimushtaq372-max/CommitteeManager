package com.example.committeemanager.ui.qura

import com.example.committeemanager.utils.themeColor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.LayoutInflater
import android.view.View
import androidx.core.content.ContextCompat
import com.example.committeemanager.R
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.databinding.LayoutWinnerCardBinding
import com.example.committeemanager.utils.lightThemed

/** Everything shown on the gold winner card. */
data class WinnerCardData(
    val committeeName: String,
    val winnerName: String,
    val monthIndex: Int,
    val monthYear: String,
    val amount: Long,
) {
    companion object {
        fun from(committee: Committee, winnerName: String, monthIndex: Int) = WinnerCardData(
            committeeName = committee.name,
            winnerName = winnerName,
            monthIndex = monthIndex,
            monthYear = QuraLogic.format(QuraLogic.dueDate(committee, monthIndex), "MMM yyyy"),
            amount = QuraLogic.potAmount(committee),
        )
    }
}

object WinnerCard {

    /** Fills a card. [shareStyle] adds the committee name and "QURA DRAW" footer. */
    fun bind(card: LayoutWinnerCardBinding, data: WinnerCardData, shareStyle: Boolean) {
        val context = card.root.context
        card.tvCardName.text = data.winnerName
        card.tvCardCommittee.text = data.committeeName
        card.tvCardCommittee.visibility = if (shareStyle) View.VISIBLE else View.GONE
        card.tvCardFooter.visibility = if (shareStyle) View.VISIBLE else View.GONE
        if (shareStyle) {
            card.tvCardMonth.text = context.getString(R.string.month_year_index, data.monthYear, data.monthIndex + 1)
            card.tvCardAmount.text = QuraLogic.formatRs(data.amount)
        } else {
            card.tvCardMonth.text = context.getString(R.string.month_label, data.monthIndex + 1, data.monthYear)
            card.tvCardAmount.text = context.getString(R.string.receives_amount, QuraLogic.formatRs(data.amount))
        }
    }

    /** Draws only the card (transparent around it) at [widthPx] wide. Always light, whatever the app theme. */
    fun renderCard(appContext: Context, data: WinnerCardData, widthPx: Int): Bitmap {
        val context = appContext.lightThemed()
        val card = LayoutWinnerCardBinding.inflate(LayoutInflater.from(context))
        bind(card, data, shareStyle = true)
        val scale = widthPx / (260f * context.resources.displayMetrics.density)
        val root = card.root
        root.measure(
            View.MeasureSpec.makeMeasureSpec((260f * context.resources.displayMetrics.density).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        val bitmap = Bitmap.createBitmap(widthPx, (root.measuredHeight * scale).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        root.draw(canvas)
        return bitmap
    }

    /** A square share picture: blue background, confetti and the card in the middle. */
    fun renderSharePicture(appContext: Context, data: WinnerCardData, size: Int = 1080): Bitmap {
        val context = appContext.lightThemed()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawBackground(context, canvas, size, size)
        val card = renderCard(context, data, (size * 0.62f).toInt())
        canvas.save()
        canvas.rotate(-3f, size / 2f, size / 2f)
        canvas.drawBitmap(card, (size - card.width) / 2f, (size - card.height) / 2f, null)
        canvas.restore()
        card.recycle()
        return bitmap
    }

    fun drawBackground(appContext: Context, canvas: Canvas, width: Int, height: Int) {
        val context = appContext.lightThemed()
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), context.themeColor(R.attr.brand600), context.themeColor(R.attr.brand850), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        ContextCompat.getDrawable(context, R.drawable.bg_confetti)?.let {
            it.setBounds(0, 0, width, (width * 200f / 360f).toInt())
            it.draw(canvas)
            canvas.save()
            canvas.rotate(180f, width / 2f, height / 2f)
            it.draw(canvas)
            canvas.restore()
        }
    }
}
