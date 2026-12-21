package com.example.committeemanager.ui.reports

import com.example.committeemanager.utils.themeColor

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.view.View
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the report section to a PNG or PDF and opens the share sheet.
 * Always on a white page with light colors; pass a view inflated with [com.example.committeemanager.utils.lightThemed]
 * so the export looks the same whatever theme the app is in.
 */
class ReportExporter(private val context: Context) {

    fun shareAsImage(content: View, title: String, subtitle: String, chooserTitle: String) {
        val bitmap = render(content, title, subtitle)
        val file = exportFile(title, "png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        share(file, "image/png", chooserTitle)
    }

    fun shareAsPdf(content: View, title: String, subtitle: String, chooserTitle: String) {
        val bitmap = render(content, title, subtitle)
        val document = PdfDocument()
        try {
            // Fit the rendered report onto an A4-width page (595pt).
            val scale = A4_WIDTH_PT / bitmap.width
            val pageHeight = (bitmap.height * scale).toInt()
            val page = document.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT.toInt(), pageHeight, 1).create())
            page.canvas.scale(scale, scale)
            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
            document.finishPage(page)

            val file = exportFile(title, "pdf")
            FileOutputStream(file).use(document::writeTo)
            share(file, "application/pdf", chooserTitle)
        } finally {
            document.close()
            bitmap.recycle()
        }
    }

    private fun render(content: View, title: String, subtitle: String): Bitmap {
        val density = context.resources.displayMetrics.density
        val padding = (20 * density).toInt()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = context.themeColor(com.example.committeemanager.R.attr.brand900)
            textSize = 20 * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6C7893.toInt()
            textSize = 12 * density
        }
        val headerHeight = (titlePaint.textSize + subtitlePaint.textSize + 18 * density).toInt()

        val bitmap = Bitmap.createBitmap(
            content.width + padding * 2,
            content.height + headerHeight + padding * 2,
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        canvas.drawText(title, padding.toFloat(), padding + titlePaint.textSize, titlePaint)
        canvas.drawText(
            subtitle,
            padding.toFloat(),
            padding + titlePaint.textSize + 8 * density + subtitlePaint.textSize,
            subtitlePaint,
        )
        canvas.translate(padding.toFloat(), (padding + headerHeight).toFloat())
        content.draw(canvas)
        return bitmap
    }

    private fun exportFile(title: String, extension: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = title.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().replace(' ', '_').ifEmpty { "report" }
        return File(dir, "$safeName.$extension")
    }

    private fun share(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    companion object {
        private const val A4_WIDTH_PT = 595f
    }
}
