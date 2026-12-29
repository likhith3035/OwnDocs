package com.likhith.auradocs.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.likhith.auradocs.data.CropQuad
import com.likhith.auradocs.data.FilterPreset
import com.likhith.auradocs.data.ImageAdjustments
import com.likhith.auradocs.data.RedactBox
import com.likhith.auradocs.data.SignatureStamp
import com.likhith.auradocs.data.TextStamp
import com.likhith.auradocs.data.WatermarkConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Memory-safe document decoding, perspective flattening, and enhancement filters.
 * Features a dedicated [FilterPreset.CERTIFICATE_COLOR] mode that brightens paper whites
 * while keeping gold seals, blue pen signatures, red stamps, and borders vivid.
 */
object ImageFilters {

    fun decodeUprightBitmap(context: Context, uri: Uri, maxDimension: Int = 2200): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        val largest = max(bounds.outWidth, bounds.outHeight)
        while (largest / (sample * 2) >= maxDimension) sample *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val deg = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg == 0f) return decoded
        val rotated = rotateBitmap(decoded, deg)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    fun applyPipeline(
        source: Bitmap,
        quad: CropQuad,
        filter: FilterPreset,
        rotationDeg: Int,
    ): Bitmap {
        val warped = if (quad.isFullFrame()) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            warpPerspective(source, quad)
        }
        val rotated = if (rotationDeg % 360 != 0) {
            val r = rotateBitmap(warped, rotationDeg.toFloat())
            if (r !== warped) warped.recycle()
            r
        } else {
            warped
        }
        val filtered = applyFilter(rotated, filter)
        if (filtered !== rotated) rotated.recycle()
        return filtered
    }

    /** Permanently burns solid blackout rectangles onto a bitmap (e.g. Masked Aadhaar / bank details). */
    fun applyRedactions(base: Bitmap, boxes: List<RedactBox>): Bitmap {
        if (boxes.isEmpty()) return base
        val mutable = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val pw = mutable.width.toFloat()
        val ph = mutable.height.toFloat()
        val blackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        for (raw in boxes) {
            val b = raw.normalized()
            if (b.rightFrac - b.leftFrac < 0.01f || b.bottomFrac - b.topFrac < 0.01f) continue
            canvas.drawRect(b.leftFrac * pw, b.topFrac * ph, b.rightFrac * pw, b.bottomFrac * ph, blackPaint)
        }
        return mutable
    }

    /** Draws a clean anti-misuse diagonal tiled watermark across a page bitmap. */
    fun applyWatermark(base: Bitmap, config: WatermarkConfig?): Bitmap {
        if (config == null || config.text.isBlank()) return base
        val mutable = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val pw = mutable.width.toFloat()
        val ph = mutable.height.toFloat()
        val dateStr = if (config.includeDate) {
            " · ${SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())}"
        } else ""
        val label = "${config.text.trim().uppercase(Locale.US)}$dateStr"
        val alpha = (config.opacity.coerceIn(0.08f, 0.55f) * 255f).toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 20, 24, 34)
            textSize = (pw * 0.036f).coerceIn(18f, 52f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.06f
        }
        val stepX = (paint.measureText(label) * 1.28f).coerceAtLeast(pw * 0.48f)
        val stepY = (paint.textSize * 5.2f).coerceAtLeast(ph * 0.17f)

        canvas.save()
        canvas.rotate(-28f, pw / 2f, ph / 2f)
        var y = -ph * 0.4f
        var row = 0
        while (y < ph * 1.5f) {
            val offset = if (row % 2 == 0) 0f else stepX * 0.5f
            var x = -pw * 0.4f + offset
            while (x < pw * 1.5f) {
                canvas.drawText(label, x, y, paint)
                x += stepX
            }
            y += stepY
            row++
        }
        canvas.restore()
        return mutable
    }

    /** Composites non-destructive form-fill text stamps crisply on top of a page. */
    fun compositeTextStamps(base: Bitmap, stamps: List<TextStamp>): Bitmap {
        if (stamps.isEmpty()) return base
        val mutable = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val pw = mutable.width.toFloat()
        val ph = mutable.height.toFloat()

        for (raw in stamps) {
            val s = raw.clamped()
            if (s.text.isBlank()) continue
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = s.colorHex.toInt()
                textSize = (pw * s.sizeFrac).coerceIn(14f, 120f)
                typeface = Typeface.create(
                    Typeface.DEFAULT,
                    if (s.isBold) Typeface.BOLD else Typeface.NORMAL,
                )
                textAlign = Paint.Align.CENTER
            }
            val lines = s.text.lines()
            val lineH = paint.textSize * 1.24f
            val totalH = lineH * lines.size
            val cx = pw * s.centerXFrac
            var y = ph * s.centerYFrac - totalH / 2f + paint.textSize * 0.85f
            lines.forEach { line ->
                canvas.drawText(line, cx, y, paint)
                y += lineH
            }
        }
        return mutable
    }

    /** Applies manual non-destructive brightness, contrast, and shadow-lift tonal corrections. */
    fun applyAdjustments(source: Bitmap, raw: ImageAdjustments): Bitmap {
        val adj = raw.clamped()
        if (adj.isNeutral()) return source
        // Shadow lift raises dark tones cleanly via soft brightness boost + slight contrast compensation
        val effectiveBrightness = adj.brightness + (adj.shadowLift * 38f)
        val effectiveContrast = (adj.contrast - adj.shadowLift * 0.14f).coerceIn(0.6f, 1.8f)
        return applyColorMatrix(
            source = source,
            contrast = effectiveContrast,
            brightness = effectiveBrightness,
            saturation = 1f,
        )
    }

    /** Composites non-destructive signature PNG + optional date stamps crisply on top of a processed page. */
    fun compositeStamps(base: Bitmap, stamps: List<SignatureStamp>): Bitmap {
        if (stamps.isEmpty()) return base
        val mutable = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val pw = mutable.width.toFloat()
        val ph = mutable.height.toFloat()

        for (rawStamp in stamps) {
            val s = rawStamp.clamped()
            val sigFile = File(s.signaturePath)
            if (!sigFile.exists()) continue
            val sigBmp = BitmapFactory.decodeFile(sigFile.absolutePath) ?: continue
            val drawW = pw * s.widthFrac
            val aspect = sigBmp.height.toFloat() / sigBmp.width.coerceAtLeast(1).toFloat()
            val drawH = drawW * aspect
            val cx = pw * s.centerXFrac
            val cy = ph * s.centerYFrac

            canvas.save()
            canvas.rotate(s.rotationDeg, cx, cy)
            val rect = RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
            canvas.drawBitmap(sigBmp, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

            if (!s.dateLabel.isNullOrBlank()) {
                val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(20, 32, 66)
                    textSize = (drawW * 0.11f).coerceIn(14f, 42f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(s.dateLabel, cx, rect.bottom + datePaint.textSize * 1.15f, datePaint)
            }
            canvas.restore()
            sigBmp.recycle()
        }
        return mutable
    }

    fun warpPerspective(source: Bitmap, quad: CropQuad): Bitmap {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val src = floatArrayOf(
            quad.topLeft.x * w, quad.topLeft.y * h,
            quad.topRight.x * w, quad.topRight.y * h,
            quad.bottomRight.x * w, quad.bottomRight.y * h,
            quad.bottomLeft.x * w, quad.bottomLeft.y * h,
        )
        val topW = hypot(src[2] - src[0], src[3] - src[1])
        val botW = hypot(src[4] - src[6], src[5] - src[7])
        val leftH = hypot(src[6] - src[0], src[7] - src[1])
        val rightH = hypot(src[4] - src[2], src[5] - src[3])

        val outW = max(topW, botW).roundToInt().coerceIn(64, 2400)
        val outH = max(leftH, rightH).roundToInt().coerceIn(64, 3200)
        val dst = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat(),
        )
        val matrix = Matrix().apply {
            setPolyToPoly(src, 0, dst, 0, 4)
        }
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(
            source,
            matrix,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        return out
    }

    fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        val m = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
    }

    /** Composites a non-destructive transparent PNG markup layer (highlighter / pen / whiteout eraser). */
    fun compositeMarkupOverlay(base: Bitmap, overlayPath: String?): Bitmap {
        if (overlayPath.isNullOrBlank()) return base
        val f = File(overlayPath)
        if (!f.exists()) return base
        val overlay = BitmapFactory.decodeFile(f.absolutePath) ?: return base
        val mutable = base.copy(Bitmap.Config.ARGB_8888, true)
        Canvas(mutable).drawBitmap(
            overlay,
            null,
            RectF(0f, 0f, mutable.width.toFloat(), mutable.height.toFloat()),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        overlay.recycle()
        return mutable
    }

    /**
     * **Adaptive Illumination / Shadow Flattening** (Magic Pro — kills phone shadows & dim tube-light falloff).
     * Estimates background lighting on a tiny blurred map, then normalizes every pixel cleanly toward white paper
     * while preserving vivid ink, stamps, and seals.
     */
    fun flattenShadows(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val mapW = 56
        val mapH = max(40, (mapW.toFloat() * h / w.coerceAtLeast(1)).roundToInt())
        val small = Bitmap.createScaledBitmap(source, mapW, mapH, true)
        val bgPixels = IntArray(mapW * mapH)
        small.getPixels(bgPixels, 0, mapW, 0, 0, mapW, mapH)
        small.recycle()

        // Light 3x3 max/smooth pass so dark text strokes don't pull down the background estimate
        val smoothed = IntArray(mapW * mapH)
        for (y in 0 until mapH) {
            for (x in 0 until mapW) {
                var maxR = 40; var maxG = 40; var maxB = 40
                for (dy in -1..1) {
                    val ny = (y + dy).coerceIn(0, mapH - 1)
                    for (dx in -1..1) {
                        val nx = (x + dx).coerceIn(0, mapW - 1)
                        val p = bgPixels[ny * mapW + nx]
                        val r = Color.red(p); val g = Color.green(p); val b = Color.blue(p)
                        if (r > maxR) maxR = r
                        if (g > maxG) maxG = g
                        if (b > maxB) maxB = b
                    }
                }
                smoothed[y * mapW + x] = Color.rgb(maxR, maxG, maxB)
            }
        }
        val bgMap = Bitmap.createBitmap(smoothed, mapW, mapH, Bitmap.Config.ARGB_8888)
        val upscaledBg = Bitmap.createScaledBitmap(bgMap, w, h, true)
        bgMap.recycle()

        val srcPx = IntArray(w * h)
        val bgPx = IntArray(w * h)
        source.getPixels(srcPx, 0, w, 0, 0, w, h)
        upscaledBg.getPixels(bgPx, 0, w, 0, 0, w, h)
        upscaledBg.recycle()

        for (i in srcPx.indices) {
            val sp = srcPx[i]
            val bp = bgPx[i]
            val br = Color.red(bp).coerceAtLeast(60)
            val bg = Color.green(bp).coerceAtLeast(60)
            val bb = Color.blue(bp).coerceAtLeast(60)
            val nr = ((Color.red(sp) * 246) / br).coerceIn(0, 255)
            val ng = ((Color.green(sp) * 246) / bg).coerceIn(0, 255)
            val nb = ((Color.blue(sp) * 246) / bb).coerceIn(0, 255)
            srcPx[i] = Color.rgb(nr, ng, nb)
        }
        val flat = Bitmap.createBitmap(srcPx, w, h, Bitmap.Config.ARGB_8888)
        val crisp = applyColorMatrix(flat, contrast = 1.16f, brightness = 6f, saturation = 1.18f)
        flat.recycle()
        return crisp
    }

    fun applyFilter(source: Bitmap, preset: FilterPreset): Bitmap {
        return when (preset) {
            FilterPreset.ORIGINAL -> source.copy(Bitmap.Config.ARGB_8888, false)
            FilterPreset.MAGIC_PRO -> flattenShadows(source)
            FilterPreset.CERTIFICATE_COLOR -> applyColorMatrix(
                source = source,
                // Gentle paper brightening + slight contrast + vivid saturation to preserve seals, stamps & blue ink!
                contrast = 1.18f,
                brightness = 14f,
                saturation = 1.24f,
            )
            FilterPreset.CRISP_TEXT -> applyColorMatrix(
                source = source,
                contrast = 1.48f,
                brightness = 20f,
                saturation = 0.85f,
            )
            FilterPreset.CLEAN_BW -> applyColorMatrix(
                source = source,
                contrast = 1.65f,
                brightness = 24f,
                saturation = 0f,
            )
        }
    }

    private fun applyColorMatrix(
        source: Bitmap,
        contrast: Float,
        brightness: Float,
        saturation: Float,
    ): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val t = (1f - contrast) * 128f + brightness
        val tone = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, t,
                0f, contrast, 0f, 0f, t,
                0f, 0f, contrast, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val sat = ColorMatrix().apply { setSaturation(saturation) }
        tone.postConcat(sat)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(tone)
        }
        Canvas(out).drawBitmap(source, 0f, 0f, paint)
        return out
    }
}
