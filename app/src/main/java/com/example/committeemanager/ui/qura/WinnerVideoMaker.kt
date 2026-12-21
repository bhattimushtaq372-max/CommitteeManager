package com.example.committeemanager.ui.qura

import com.example.committeemanager.utils.themeColor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.example.committeemanager.utils.lightThemed
import java.io.File
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Makes an MP4 of the whole draw: parchis shake in the bowl while the names light up in turn,
 * one parchi flies out and opens to show the winner's name, the winner card pops in, then "Qura complete".
 * Frames are drawn with a hardware canvas straight into the H.264 encoder's input surface.
 */
class WinnerVideoMaker(appContext: Context) {

    /** Light-themed so the saved video looks the same in light and dark mode. */
    private val context: Context = appContext.lightThemed()

    private val width = 720
    private val height = 1280
    private val fps = 30
    private val durationSec = 9

    /** Renders the card bitmap; call on the main thread (it inflates views). */
    fun renderCard(data: WinnerCardData): Bitmap = WinnerCard.renderCard(context, data, (width * 0.72f).toInt())

    /** Encodes the video; call off the main thread. Recycles [card]. */
    fun make(card: Bitmap, data: WinnerCardData, candidates: List<String>): File {
        val out = File(File(context.cacheDir, "exports").apply { mkdirs() }, "qura_winner.mp4")
        val background = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            WinnerCard.drawBackground(context, Canvas(it), width, height)
        }

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = encoder.createInputSurface()
        encoder.start()
        val muxer = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val state = DrainState()

        try {
            val confetti = List(70) { Confetti() }
            val scene = DrawScene(data, candidates)
            val total = fps * durationSec
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            for (frame in 0 until total) {
                val t = frame / fps.toFloat()
                val canvas = surface.lockHardwareCanvas()
                try {
                    canvas.drawBitmap(background, 0f, 0f, null)
                    scene.draw(canvas, t, paint)
                    if (t >= CARD_AT) {
                        confetti.forEach { it.draw(canvas, t - CARD_AT, paint) }
                        drawCard(canvas, card, t - CARD_AT, paint)
                    }
                    if (t >= DONE_AT) scene.drawDone(canvas, t - DONE_AT, card.height, paint)
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }
                drain(encoder, muxer, state, endOfStream = false)
            }
            encoder.signalEndOfInputStream()
            drain(encoder, muxer, state, endOfStream = true)
        } finally {
            runCatching { encoder.stop() }
            encoder.release()
            surface.release()
            if (state.muxerStarted) runCatching { muxer.stop() }
            muxer.release()
            background.recycle()
            card.recycle()
            bitmapCache.values.forEach(Bitmap::recycle)
        }
        return out
    }

    private fun drawCard(canvas: Canvas, card: Bitmap, t: Float, paint: Paint) {
        // 0–0.7 s: grow with a small overshoot and spin into place, then a gentle float.
        val p = (t / 0.7f).coerceIn(0f, 1f)
        val overshoot = 1f + 0.12f * sin(p * PI).toFloat()
        val scale = (0.25f + 0.75f * p) * overshoot
        val rotation = -25f + 22f * p + if (p >= 1f) sin((t - 0.7f) * 2f).toFloat() * 1.5f else 0f
        paint.alpha = (255 * p.coerceAtLeast(0.15f)).toInt()
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.rotate(rotation)
        canvas.scale(scale, scale)
        canvas.drawBitmap(card, -card.width / 2f, -card.height / 2f, paint)
        canvas.restore()
        paint.alpha = 255
    }

    private val bitmapCache = HashMap<Int, Bitmap>()

    private fun vector(res: Int, w: Int, h: Int): Bitmap = bitmapCache.getOrPut(res) {
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
            androidx.core.content.ContextCompat.getDrawable(context, res)!!.apply { setBounds(0, 0, w, h); draw(Canvas(bmp)) }
        }
    }

    private fun ease(x: Float) = x.coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) * (1f - it) }

    /** Bowl, shaking parchis, cycling name chips and the opening parchi. */
    private inner class DrawScene(private val data: WinnerCardData, candidates: List<String>) {
        private val names: List<String> = buildList {
            val pool = candidates.ifEmpty { listOf(data.winnerName) }
            addAll(pool.filter { it != data.winnerName }.take(11))
            add(minOf(size, (size + 1) / 2), data.winnerName)
        }
        private val winnerIndex = names.indexOf(data.winnerName)
        private val stepEnds: FloatArray
        private val stepIndex: IntArray
        private val bowl = vector(com.example.committeemanager.R.drawable.ic_qura_bowl, 400, 260)
        private val slips = vector(com.example.committeemanager.R.drawable.ic_qura_slips, 300, 200)
        private val slip = vector(com.example.committeemanager.R.drawable.ic_qura_slip, 90, 110)
        private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        private val chipRects: List<android.graphics.RectF>

        init {
            // Highlight steps get slower and slower, and the last one lands on the winner.
            val durations = ArrayList<Float>()
            var sum = 0f
            while (sum < SPIN_END - 0.2f) {
                val k = sum / SPIN_END
                val d = 0.06f + 0.34f * k * k
                durations += d; sum += d
            }
            val n = durations.size
            stepEnds = FloatArray(n)
            stepIndex = IntArray(n)
            var acc = 0.2f
            for (i in 0 until n) {
                acc += durations[i]
                stepEnds[i] = acc
                stepIndex[i] = Math.floorMod(winnerIndex - (n - 1 - i), names.size)
            }
            // Lay the chips out in centred rows below the bowl.
            text.textSize = 30f
            text.isFakeBoldText = true
            val rects = ArrayList<android.graphics.RectF>()
            val rows = ArrayList<MutableList<Float>>()
            var row = ArrayList<Float>(); var rowWidth = 0f
            for (name in names) {
                val w = text.measureText(name) + 48f
                if (rowWidth + w > width - 80f && row.isNotEmpty()) { rows += row; row = ArrayList(); rowWidth = 0f }
                row += w; rowWidth += w + 16f
            }
            if (row.isNotEmpty()) rows += row
            var y = 900f
            for (r in rows) {
                var x = (width - (r.sum() + 16f * (r.size - 1))) / 2f
                for (w in r) { rects += android.graphics.RectF(x, y, x + w, y + 62f); x += w + 16f }
                y += 78f
            }
            chipRects = rects
        }

        private fun highlighted(t: Float): Int {
            if (t < 0.2f) return -1
            for (i in stepEnds.indices) if (t < stepEnds[i]) return stepIndex[i]
            return winnerIndex
        }

        fun draw(canvas: Canvas, t: Float, paint: Paint) {
            val sceneAlpha = 1f - ease((t - CARD_AT + 0.4f) / 0.5f)
            // Header
            text.isFakeBoldText = true
            text.textSize = 44f
            text.color = context.themeColor(com.example.committeemanager.R.attr.onBrand)
            text.alpha = (255 * sceneAlpha).toInt()
            canvas.drawText(data.committeeName, width / 2f, 150f, text)
            text.isFakeBoldText = false
            text.textSize = 28f
            text.color = context.themeColor(com.example.committeemanager.R.attr.brand100)
            text.alpha = (255 * sceneAlpha).toInt()
            canvas.drawText(context.getString(com.example.committeemanager.R.string.month_year_index, data.monthYear, data.monthIndex + 1), width / 2f, 198f, text)

            // Bowl + parchis (they shake hardest in the middle of the spin)
            val bowlFade = sceneAlpha * (1f - 0.6f * ease((t - SPIN_END - 1f) / 0.6f))
            paint.alpha = (255 * bowlFade).toInt()
            val shake = if (t < SPIN_END) sin(t * PI.toFloat() / SPIN_END).let { it * it } else 0f
            canvas.save()
            canvas.translate(width / 2f + sin(t * 38f) * 10f * shake, 470f + kotlin.math.abs(sin(t * 31f)) * -14f * shake)
            canvas.rotate(sin(t * 27f) * 7f * shake)
            canvas.drawBitmap(slips, -slips.width / 2f, -slips.height / 2f, paint)
            canvas.restore()
            canvas.drawBitmap(bowl, (width - bowl.width) / 2f, 520f, paint)
            paint.alpha = 255

            // Name chips
            val chipAlpha = sceneAlpha * (1f - ease((t - SLIP_OPEN) / 0.5f))
            if (chipAlpha > 0f) {
                val lit = highlighted(t)
                text.textSize = 30f
                text.isFakeBoldText = true
                names.forEachIndexed { i, name ->
                    val r = chipRects.getOrNull(i) ?: return@forEachIndexed
                    val on = i == lit
                    paint.color = if (on) context.themeColor(com.example.committeemanager.R.attr.accent300) else 0x33FFFFFF
                    paint.alpha = (paint.alpha * chipAlpha).toInt()
                    canvas.drawRoundRect(r, 31f, 31f, paint)
                    text.color = if (on) context.themeColor(com.example.committeemanager.R.attr.onAccent) else context.themeColor(com.example.committeemanager.R.attr.onBrand)
                    text.alpha = (255 * chipAlpha).toInt()
                    canvas.drawText(name, r.centerX(), r.centerY() + 10f, text)
                }
                if (t < SPIN_END) {
                    text.isFakeBoldText = false
                    text.textSize = 30f
                    text.color = 0xFFFFE07A.toInt()
                    text.alpha = (255 * (0.6f + 0.4f * sin(t * 6f)).coerceIn(0f, 1f) * chipAlpha).toInt()
                    canvas.drawText(context.getString(com.example.committeemanager.R.string.drawing), width / 2f, 1180f, text)
                }
            }

            // One parchi flies out of the bowl, grows and opens to show the name.
            if (t >= SPIN_END && t < CARD_AT + 0.4f) {
                val fly = ease((t - SPIN_END) / (SLIP_OPEN - SPIN_END))
                if (t < SLIP_OPEN) {
                    val cx = width / 2f
                    val cy = 560f - 160f * fly - 40f * sin(fly * PI.toFloat())
                    val scale = 1f + 1.2f * fly
                    canvas.save()
                    canvas.translate(cx, cy)
                    canvas.rotate(-30f + 30f * fly + 360f * fly)
                    canvas.scale(scale, scale)
                    canvas.drawBitmap(slip, -slip.width / 2f, -slip.height / 2f, paint)
                    canvas.restore()
                } else {
                    val open = ease((t - SLIP_OPEN) / 0.45f)
                    val fade = 1f - ease((t - CARD_AT) / 0.4f)
                    val w = 560f
                    val h = 300f * open
                    val top = 420f - h / 2f
                    paint.color = 0xFFFFF8E7.toInt()
                    paint.alpha = (255 * fade).toInt()
                    paint.setShadowLayer(18f, 0f, 8f, 0x55000000)
                    canvas.drawRoundRect((width - w) / 2f, top, (width + w) / 2f, top + h, 22f, 22f, paint)
                    paint.clearShadowLayer()
                    // fold line
                    paint.color = 0x22000000
                    paint.alpha = (34 * fade).toInt()
                    canvas.drawRect((width - w) / 2f + 20f, 420f - 1f, (width + w) / 2f - 20f, 420f + 1f, paint)
                    if (open > 0.6f) {
                        val a = ((open - 0.6f) / 0.4f * fade).coerceIn(0f, 1f)
                        text.isFakeBoldText = false
                        text.textSize = 28f
                        text.color = 0xFF6B7A99.toInt()
                        text.alpha = (255 * a).toInt()
                        canvas.drawText(context.getString(com.example.committeemanager.R.string.parchi_says), width / 2f, 360f, text)
                        text.typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
                        text.textSize = 72f
                        while (text.measureText(data.winnerName) > w - 60f && text.textSize > 30f) text.textSize -= 4f
                        text.color = 0xFF0B1B3D.toInt()
                        text.alpha = (255 * a).toInt()
                        canvas.drawText(data.winnerName, width / 2f, 470f, text)
                        text.typeface = android.graphics.Typeface.DEFAULT
                    }
                    paint.alpha = 255
                }
            }
            text.alpha = 255
        }

        /** Green tick and "Qura complete" under the card. */
        fun drawDone(canvas: Canvas, t: Float, cardHeight: Int, paint: Paint) {
            val p = ease(t / 0.4f)
            val y = height / 2f + cardHeight / 2f + 90f
            canvas.save()
            canvas.translate(width / 2f, y)
            canvas.scale(p, p)
            paint.color = 0xFF22B35E.toInt()
            canvas.drawCircle(0f, 0f, 38f, paint)
            paint.color = android.graphics.Color.WHITE
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 8f
            paint.strokeCap = Paint.Cap.ROUND
            canvas.drawPath(android.graphics.Path().apply { moveTo(-16f, 1f); lineTo(-4f, 13f); lineTo(18f, -11f) }, paint)
            paint.style = Paint.Style.FILL
            canvas.restore()
            text.isFakeBoldText = true
            text.textSize = 36f
            text.color = context.themeColor(com.example.committeemanager.R.attr.onBrand)
            text.alpha = (255 * p).toInt()
            canvas.drawText(context.getString(com.example.committeemanager.R.string.qura_complete), width / 2f, y + 90f, text)
            text.alpha = 255
        }
    }

    private companion object {
        const val SPIN_END = 3.6f
        const val SLIP_OPEN = 4.5f
        const val CARD_AT = 6.0f
        const val DONE_AT = 7.6f
    }

    private inner class Confetti {
        private val x = Random.nextFloat() * width
        private val startY = -Random.nextFloat() * height
        private val speed = 180f + Random.nextFloat() * 260f
        private val spin = Random.nextFloat() * 360f
        private val w = 10f + Random.nextFloat() * 10f
        private val h = 6f + Random.nextFloat() * 14f
        private val color = listOf(0xFFFFC93C, 0xFFFFFFFF, 0xFFFFD966, 0xFFF2726F).random().toInt()

        fun draw(canvas: Canvas, t: Float, paint: Paint) {
            val y = (startY + speed * t) % (height + 40f)
            paint.color = color
            canvas.save()
            canvas.translate(x + sin(t * 2f + x).toFloat() * 14f, y)
            canvas.rotate(spin + t * 200f)
            canvas.drawRect(-w / 2, -h / 2, w / 2, h / 2, paint)
            canvas.restore()
        }
    }

    private class DrainState {
        var track = -1
        var muxerStarted = false
        var frames = 0L
    }

    private fun drain(encoder: MediaCodec, muxer: MediaMuxer, state: DrainState, endOfStream: Boolean) {
        val info = MediaCodec.BufferInfo()
        while (true) {
            val index = encoder.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 2_000L)
            when {
                index == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) return
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    state.track = muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                    state.muxerStarted = true
                }
                index >= 0 -> {
                    val buffer = encoder.getOutputBuffer(index)
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                    if (info.size > 0 && buffer != null && state.muxerStarted) {
                        // Frames are drawn faster than real time, so give them evenly spaced timestamps.
                        info.presentationTimeUs = state.frames * 1_000_000L / fps
                        state.frames++
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        muxer.writeSampleData(state.track, buffer, info)
                    }
                    encoder.releaseOutputBuffer(index, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
        }
    }
}
