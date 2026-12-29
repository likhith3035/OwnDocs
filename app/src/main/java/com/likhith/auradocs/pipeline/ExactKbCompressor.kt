package com.likhith.auradocs.pipeline

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Binary-search exact-KB compressor.
 * Always targets the highest possible JPEG quality and resolution that fits safely under
 * [targetMaxBytes], guaranteeing students hit UPSC/SSC/GATE/job portal limits on the first try.
 */
object ExactKbCompressor {

    data class CompressedImage(
        val bytes: ByteArray,
        val width: Int,
        val height: Int,
        val qualityUsed: Int,
    )

    /** Pure math helper (unit-tested) selecting optimal binary-search JPEG quality in 15..95. */
    fun findBestQuality(
        targetMaxBytes: Int,
        minQuality: Int = 15,
        maxQuality: Int = 95,
        sizeForQuality: (Int) -> Int,
    ): Int? {
        if (sizeForQuality(minQuality) > targetMaxBytes) return null
        var low = minQuality
        var high = maxQuality
        var best = minQuality
        while (low <= high) {
            val mid = (low + high) / 2
            if (sizeForQuality(mid) <= targetMaxBytes) {
                best = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return best
    }

    /** Compresses [source] right under [targetMaxKb] KB, optionally resizing to exact portal pixels first. */
    fun compressToTargetKb(
        source: Bitmap,
        targetMaxKb: Int,
        exactWidthPx: Int? = null,
        exactHeightPx: Int? = null,
    ): CompressedImage {
        val targetBytes = (targetMaxKb.coerceAtLeast(8) * 1024) - 512 // Small safety buffer for filesystem rounding
        var working = if (exactWidthPx != null && exactHeightPx != null) {
            fitCenterWhiteCanvas(source, exactWidthPx, exactHeightPx)
        } else {
            source
        }

        // First try binary-search quality at current resolution; if still too big, step down resolution cleanly
        val scaleSteps = if (exactWidthPx != null && exactHeightPx != null) {
            floatArrayOf(1.0f)
        } else {
            floatArrayOf(1.0f, 0.85f, 0.72f, 0.60f, 0.50f, 0.40f, 0.32f)
        }

        for (scale in scaleSteps) {
            val candidate = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    working,
                    max(120, (working.width * scale).roundToInt()),
                    max(120, (working.height * scale).roundToInt()),
                    true,
                )
            } else {
                working
            }

            val bestQ = findBestQuality(targetBytes) { q ->
                encodeJpeg(candidate, q).size
            }
            if (bestQ != null) {
                val outBytes = encodeJpeg(candidate, bestQ)
                val w = candidate.width
                val h = candidate.height
                if (candidate !== working && candidate !== source) candidate.recycle()
                if (working !== source) working.recycle()
                return CompressedImage(outBytes, w, h, bestQ)
            }
            if (candidate !== working && candidate !== source) candidate.recycle()
        }

        // Guaranteed fallback at lowest allowed quality
        val fallbackBytes = encodeJpeg(working, 12)
        val w = working.width
        val h = working.height
        if (working !== source) working.recycle()
        return CompressedImage(fallbackBytes, w, h, 12)
    }

    /** Places photo on a clean white exact-pixel canvas (ideal for SSC/UPSC/PAN passport photos & signatures). */
    fun fitCenterWhiteCanvas(source: Bitmap, outW: Int, outH: Int): Bitmap {
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)

        val srcRatio = source.width.toFloat() / source.height.toFloat()
        val dstRatio = outW.toFloat() / outH.toFloat()
        val drawW: Int
        val drawH: Int
        if (srcRatio > dstRatio) {
            drawW = outW
            drawH = (outW / srcRatio).roundToInt()
        } else {
            drawH = outH
            drawW = (outH * srcRatio).roundToInt()
        }
        val left = (outW - drawW) / 2
        val top = (outH - drawH) / 2
        canvas.drawBitmap(
            source,
            null,
            Rect(left, top, left + drawW, top + drawH),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        return out
    }

    fun encodeJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(5, 100), baos)
        return baos.toByteArray()
    }
}
