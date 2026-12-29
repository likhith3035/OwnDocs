package com.likhith.auradocs.pipeline

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Editable segmentation state holding the source portrait + normalized alpha mask (`0f..1f`)
 * so background color swaps, edge feathering, and manual Erase/Restore brushes run instantly.
 */
class PassportCutout(
    val source: Bitmap,
    val mask: FloatArray,
    val usedMlKit: Boolean,
) {
    val width: Int get() = source.width
    val height: Int get() = source.height

    fun cloneMask(): FloatArray = mask.copyOf()
}

/**
 * **Hybrid Offline Passport Background Engine:**
 * 1. Primary: Google ML Kit **Selfie Segmentation** (bundled TFLite model — works 100% offline immediately!)
 *    with smooth alpha curve + hair-edge color-spill neutralization.
 * 2. Fallback: Pure-Kotlin **corner-sampled background flood-fill & chroma matte** if segmentation fails
 *    or detects an unusable mask.
 * 3. Instant **manual Erase / Restore brush**, **face brightness lift**, **zoom/pan framing**,
 *    and exact physical millimeter **2 / 4 / 6 / 8 print sheet renderer** (`4×6"` & `A4`, PDF & JPG).
 */
object PassportBackgroundEngine {

    private val segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        Segmentation.getClient(options)
    }

    suspend fun computeCutout(input: Bitmap): PassportCutout = withContext(Dispatchers.Default) {
        val scaled = scaleMaxSide(input, 960)
        val mlMask = runCatching {
            val image = InputImage.fromBitmap(scaled, 0)
            val result = segmenter.process(image).await()
            val buffer = result.buffer
            val mw = result.width
            val mh = result.height
            buffer.rewind()
            val raw = FloatArray(mw * mh) { buffer.float.coerceIn(0f, 1f) }
            val upscaled = resampleMask(raw, mw, mh, scaled.width, scaled.height)
            // Soft S-curve sharpening eliminates hazy halo while keeping hair strands natural
            var fgCount = 0
            for (i in upscaled.indices) {
                val c = smoothStep(0.28f, 0.76f, upscaled[i])
                upscaled[i] = c
                if (c > 0.5f) fgCount++
            }
            val ratio = fgCount.toFloat() / upscaled.size.coerceAtLeast(1)
            if (ratio in 0.06f..0.96f) upscaled else null
        }.getOrNull()

        if (mlMask != null) {
            PassportCutout(source = scaled, mask = mlMask, usedMlKit = true)
        } else {
            PassportCutout(source = scaled, mask = fallbackCornerMatte(scaled), usedMlKit = false)
        }
    }

    /** Paints a soft circular brush stroke (`erase = true` removes BG, `erase = false` restores subject). */
    fun paintMaskStroke(
        mask: FloatArray,
        width: Int,
        height: Int,
        normX: Float,
        normY: Float,
        radiusFrac: Float,
        erase: Boolean,
    ) {
        val cx = normX * width
        val cy = normY * height
        val r = (radiusFrac * min(width, height)).coerceAtLeast(6f)
        val rSq = r * r
        val x0 = max(0, (cx - r).toInt())
        val x1 = min(width - 1, (cx + r).toInt())
        val y0 = max(0, (cy - r).toInt())
        val y1 = min(height - 1, (cy + r).toInt())
        for (y in y0..y1) {
            val dy = y - cy
            val rowOff = y * width
            for (x in x0..x1) {
                val dx = x - cx
                val dSq = dx * dx + dy * dy
                if (dSq <= rSq) {
                    val falloff = (1f - sqrt(dSq) / r).coerceIn(0f, 1f)
                    val strength = smoothStep(0f, 0.65f, falloff)
                    val idx = rowOff + x
                    mask[idx] = if (erase) {
                        (mask[idx] * (1f - strength)).coerceIn(0f, 1f)
                    } else {
                        (mask[idx] + (1f - mask[idx]) * strength).coerceIn(0f, 1f)
                    }
                }
            }
        }
    }

    /**
     * Composites the portrait onto a plain passport background with **edge-spill cleanup**
     * (softly neutralizes old room/wall color bleeding around hair) and optional **brightness lift**.
     */
    fun compositeCutout(
        cutout: PassportCutout,
        mask: FloatArray,
        bgPreset: PassportBgPreset,
        brightness: Float = 0f,
    ): Bitmap {
        val bgColor = bgPreset.colorArgb ?: run {
            return if (abs(brightness) < 0.5f) cutout.source else applyBrightness(cutout.source, brightness)
        }
        val w = cutout.width
        val h = cutout.height
        val srcPixels = IntArray(w * h)
        cutout.source.getPixels(srcPixels, 0, w, 0, 0, w, h)
        val outPixels = IntArray(w * h)

        val br = Color.red(bgColor)
        val bg = Color.green(bgColor)
        val bb = Color.blue(bgColor)
        val bShift = brightness.roundToInt()

        for (i in srcPixels.indices) {
            val p = srcPixels[i]
            val a = mask[i].coerceIn(0f, 1f)
            var sr = Color.red(p) + bShift
            var sg = Color.green(p) + bShift
            var sb = Color.blue(p) + bShift
            sr = sr.coerceIn(0, 255)
            sg = sg.coerceIn(0, 255)
            sb = sb.coerceIn(0, 255)

            // Edge-spill suppression: desaturate semi-transparent fringe slightly so old wall hue disappears
            if (a in 0.08f..0.86f) {
                val lum = (0.299f * sr + 0.587f * sg + 0.114f * sb).roundToInt()
                val desat = ((0.86f - a) * 0.45f).coerceIn(0f, 0.35f)
                sr = (sr + (lum - sr) * desat).roundToInt()
                sg = (sg + (lum - sg) * desat).roundToInt()
                sb = (sb + (lum - sb) * desat).roundToInt()
            }

            val r = (sr * a + br * (1f - a)).roundToInt().coerceIn(0, 255)
            val g = (sg * a + bg * (1f - a)).roundToInt().coerceIn(0, 255)
            val b = (sb * a + bb * (1f - a)).roundToInt().coerceIn(0, 255)
            outPixels[i] = Color.rgb(r, g, b)
        }
        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Renders the framed single passport portrait with exact zoom/pan inside the official aspect ratio. */
    fun renderFramedPortrait(
        composited: Bitmap,
        photoSize: PassportPhotoSize,
        bgColorArgb: Int,
        zoom: Float,
        panXFrac: Float,
        panYFrac: Float,
    ): Bitmap {
        val outW = photoSize.exportWidthPx
        val outH = photoSize.exportHeightPx
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(bgColorArgb)

        val baseScale = max(outW.toFloat() / composited.width, outH.toFloat() / composited.height)
        val totalScale = baseScale * zoom.coerceIn(0.75f, 3.0f)
        val drawW = composited.width * totalScale
        val drawH = composited.height * totalScale
        val left = (outW - drawW) / 2f + panXFrac * outW
        val top = (outH - drawH) / 2f + panYFrac * outH

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(composited, Matrix().apply {
            postScale(totalScale, totalScale)
            postTranslate(left, top)
        }, paint)
        return out
    }

    /** Renders a high-resolution **300 DPI printable sheet JPEG** with subtle scissor cut guides. */
    fun renderSheetBitmap(
        portrait: Bitmap,
        plan: PassportSheetPlan,
        dpi: Int = 300,
    ): Bitmap {
        val pxPerMm = dpi / 25.4f
        val sheetW = (plan.paperWidthMm * pxPerMm).roundToInt().coerceAtLeast(300)
        val sheetH = (plan.paperHeightMm * pxPerMm).roundToInt().coerceAtLeast(300)
        val out = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)

        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = (0.28f * pxPerMm).coerceAtLeast(1f)
            pathEffect = DashPathEffect(floatArrayOf(6f, 5f), 0f)
        }

        for (slot in plan.slots) {
            val rect = RectF(
                slot.xMm * pxPerMm,
                slot.yMm * pxPerMm,
                (slot.xMm + slot.widthMm) * pxPerMm,
                (slot.yMm + slot.heightMm) * pxPerMm,
            )
            canvas.drawBitmap(portrait, null, rect, bmpPaint)
            canvas.drawRect(rect, borderPaint)
        }
        return out
    }

    /** Exports the exact **physical-millimeter printable PDF sheet** via PDFBox-Android. */
    suspend fun exportSheetPdf(
        portrait: Bitmap,
        plan: PassportSheetPlan,
        outFile: File,
    ) = withContext(Dispatchers.IO) {
        val mmToPt = 72f / 25.4f
        val pageW = plan.paperWidthMm * mmToPt
        val pageH = plan.paperHeightMm * mmToPt

        PDDocument().use { pdf ->
            val page = PDPage(PDRectangle(pageW, pageH))
            pdf.addPage(page)
            val pdImg = JPEGFactory.createFromImage(pdf, portrait, 0.94f)
            PDPageContentStream(pdf, page).use { cs ->
                cs.setNonStrokingColor(1f, 1f, 1f)
                cs.addRect(0f, 0f, pageW, pageH)
                cs.fill()

                cs.setStrokingColor(0.76f, 0.80f, 0.85f)
                cs.setLineWidth(0.5f)
                for (slot in plan.slots) {
                    val x = slot.xMm * mmToPt
                    val w = slot.widthMm * mmToPt
                    val h = slot.heightMm * mmToPt
                    val y = pageH - (slot.yMm + slot.heightMm) * mmToPt
                    cs.drawImage(pdImg, x, y, w, h)
                    cs.addRect(x, y, w, h)
                    cs.stroke()
                }
            }
            FileOutputStream(outFile).use { pdf.save(it) }
        }
    }

    /** Pure-Kotlin fallback matte using corner-color sampling + soft edge feathering. */
    private fun fallbackCornerMatte(bmp: Bitmap): FloatArray {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val sampleCoords = listOf(
            0 to 0, (w - 1) to 0, 0 to (h - 1), (w - 1) to (h - 1),
            (w / 6) to 0, (5 * w / 6) to 0,
        )
        var sr = 0f; var sg = 0f; var sb = 0f
        for ((x, y) in sampleCoords) {
            val c = pixels[y * w + x]
            sr += Color.red(c)
            sg += Color.green(c)
            sb += Color.blue(c)
        }
        val n = sampleCoords.size.toFloat()
        val br = sr / n; val bg = sg / n; val bb = sb / n

        val mask = FloatArray(w * h) { 1f }
        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun tryPush(x: Int, y: Int) {
            if (x !in 0 until w || y !in 0 until h) return
            val idx = y * w + x
            if (visited[idx]) return
            val c = pixels[idx]
            val dist = sqrt(
                (Color.red(c) - br) * (Color.red(c) - br) +
                    (Color.green(c) - bg) * (Color.green(c) - bg) +
                    (Color.blue(c) - bb) * (Color.blue(c) - bb),
            )
            if (dist < 46f) {
                visited[idx] = true
                mask[idx] = 0f
                queue[tail++] = idx
            } else if (dist < 72f) {
                mask[idx] = smoothStep(46f, 72f, dist)
            }
        }

        for (x in 0 until w) {
            tryPush(x, 0)
        }
        for (y in 0 until h) {
            tryPush(0, y)
            tryPush(w - 1, y)
        }
        while (head < tail) {
            val idx = queue[head++]
            val x = idx % w
            val y = idx / w
            tryPush(x - 1, y)
            tryPush(x + 1, y)
            tryPush(x, y - 1)
            tryPush(x, y + 1)
        }
        return mask
    }

    private fun resampleMask(src: FloatArray, sw: Int, sh: Int, dw: Int, dh: Int): FloatArray {
        if (sw == dw && sh == dh) return src
        val out = FloatArray(dw * dh)
        val rx = (sw - 1).toFloat() / (dw - 1).coerceAtLeast(1)
        val ry = (sh - 1).toFloat() / (dh - 1).coerceAtLeast(1)
        for (y in 0 until dh) {
            val sy = y * ry
            val y0 = sy.toInt().coerceIn(0, sh - 1)
            val y1 = (y0 + 1).coerceIn(0, sh - 1)
            val fy = sy - y0
            for (x in 0 until dw) {
                val sx = x * rx
                val x0 = sx.toInt().coerceIn(0, sw - 1)
                val x1 = (x0 + 1).coerceIn(0, sw - 1)
                val fx = sx - x0
                val top = src[y0 * sw + x0] * (1f - fx) + src[y0 * sw + x1] * fx
                val bot = src[y1 * sw + x0] * (1f - fx) + src[y1 * sw + x1] * fx
                out[y * dw + x] = top * (1f - fy) + bot * fy
            }
        }
        return out
    }

    private fun scaleMaxSide(src: Bitmap, maxSide: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxSide) return src
        val scale = maxSide.toFloat() / longest
        val nw = (src.width * scale).roundToInt().coerceAtLeast(1)
        val nh = (src.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }

    private fun applyBrightness(src: Bitmap, brightness: Float): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = ColorMatrix(floatArrayOf(
            1f, 0f, 0f, 0f, brightness,
            0f, 1f, 0f, 0f, brightness,
            0f, 0f, 1f, 0f, brightness,
            0f, 0f, 0f, 1f, 0f,
        ))
        canvas.drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
