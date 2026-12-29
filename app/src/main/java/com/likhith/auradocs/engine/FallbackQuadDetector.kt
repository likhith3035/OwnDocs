package com.likhith.auradocs.engine

import android.graphics.Bitmap
import com.likhith.auradocs.data.CropQuad
import com.likhith.auradocs.data.NormPoint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin 100% offline edge-and-safety quad detector (works even with zero Play Services).
 *
 * Design priority: **never slice off a certificate seal, roll number, or border.**
 * When contrast is ambiguous (e.g., white paper on white desk), it safely falls back to the
 * full frame so the user can finish in 1 second using the 3x zoom loupe.
 */
object FallbackQuadDetector {

    /**
     * Finds the bright document bounding region via row/column luminance projection against the
     * image border median, then expands outward by [safeMarginFraction] (default 2%).
     */
    fun detectSafeQuad(bitmap: Bitmap, safeMarginFraction: Float = 0.02f): CropQuad {
        val sampleW = 160
        val sampleH = ((bitmap.height.toFloat() / bitmap.width.toFloat()) * sampleW)
            .toInt()
            .coerceIn(90, 240)
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)
        val pixels = IntArray(sampleW * sampleH)
        scaled.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
        if (scaled !== bitmap) scaled.recycle()

        val lum = FloatArray(pixels.size) { i ->
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            0.299f * r + 0.587f * g + 0.114f * b
        }

        val borderSamples = ArrayList<Float>(sampleW * 2 + sampleH * 2)
        for (x in 0 until sampleW) {
            borderSamples.add(lum[x])
            borderSamples.add(lum[(sampleH - 1) * sampleW + x])
        }
        for (y in 0 until sampleH) {
            borderSamples.add(lum[y * sampleW])
            borderSamples.add(lum[y * sampleW + (sampleW - 1)])
        }
        borderSamples.sort()
        val bgMedian = borderSamples[borderSamples.size / 2]

        // Compute foreground score: documents are usually brighter and slightly more uniform than desk backgrounds
        val fgMask = BooleanArray(lum.size) { i -> lum[i] - bgMedian > 22f }

        var minX = sampleW
        var maxX = -1
        var minY = sampleH
        var maxY = -1
        var fgCount = 0

        for (y in 0 until sampleH) {
            var rowHits = 0
            for (x in 0 until sampleW) {
                if (fgMask[y * sampleW + x]) rowHits++
            }
            if (rowHits > sampleW * 0.22f) {
                if (y < minY) minY = y
                if (y > maxY) maxY = y
                fgCount += rowHits
            }
        }
        for (x in 0 until sampleW) {
            var colHits = 0
            for (y in 0 until sampleH) {
                if (fgMask[y * sampleW + x]) colHits++
            }
            if (colHits > sampleH * 0.22f) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
            }
        }

        // Ambiguous or tiny detection -> keep the ENTIRE frame so zero certificate cuts ever happen!
        if (maxX <= minX || maxY <= minY) return CropQuad.FULL_SAFE
        val areaFrac = ((maxX - minX).toFloat() * (maxY - minY).toFloat()) / (sampleW * sampleH)
        if (areaFrac < 0.28f || fgCount < pixels.size * 0.14f) return CropQuad.FULL_SAFE

        val raw = CropQuad(
            topLeft = NormPoint(minX.toFloat() / sampleW, minY.toFloat() / sampleH),
            topRight = NormPoint(maxX.toFloat() / sampleW, minY.toFloat() / sampleH),
            bottomRight = NormPoint(maxX.toFloat() / sampleW, maxY.toFloat() / sampleH),
            bottomLeft = NormPoint(minX.toFloat() / sampleW, maxY.toFloat() / sampleH),
        )
        return expandWithSafeMargin(raw, safeMarginFraction)
    }

    /**
     * Expands every corner outward from the quad centroid by [marginFraction] (clamped to 0..1)
     * so printed borders, seals, signatures, and roll numbers stay safely inside the final scan.
     */
    fun expandWithSafeMargin(quad: CropQuad, marginFraction: Float): CropQuad {
        val m = marginFraction.coerceIn(0f, 0.10f)
        val cx = (quad.topLeft.x + quad.topRight.x + quad.bottomRight.x + quad.bottomLeft.x) * 0.25f
        val cy = (quad.topLeft.y + quad.topRight.y + quad.bottomRight.y + quad.bottomLeft.y) * 0.25f
        fun push(p: NormPoint): NormPoint {
            val dx = p.x - cx
            val dy = p.y - cy
            return NormPoint(
                x = (p.x + dx * m * 2f).coerceIn(0f, 1f),
                y = (p.y + dy * m * 2f).coerceIn(0f, 1f),
            )
        }
        return CropQuad(
            topLeft = push(quad.topLeft),
            topRight = push(quad.topRight),
            bottomRight = push(quad.bottomRight),
            bottomLeft = push(quad.bottomLeft),
        )
    }

    /** Lightweight Laplacian-variance sharpness check to warn on blurry certificate snaps. */
    fun isLikelyBlurry(bitmap: Bitmap, threshold: Float = 85f): Boolean {
        val w = 180
        val h = ((bitmap.height.toFloat() / bitmap.width.toFloat()) * w).toInt().coerceIn(90, 240)
        val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== bitmap) scaled.recycle()

        val g = IntArray(pixels.size) { i ->
            val p = pixels[i]
            (((p shr 16) and 0xFF) * 3 + ((p shr 8) and 0xFF) * 6 + (p and 0xFF)) / 10
        }

        var sum = 0.0
        var sumSq = 0.0
        var count = 0
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val lap = (-4 * g[row + x] + g[row + x - 1] + g[row + x + 1] + g[row - w + x] + g[row + w + x]).toDouble()
                sum += lap
                sumSq += lap * lap
                count++
            }
        }
        if (count == 0) return false
        val mean = sum / count
        val variance = (sumSq / count) - (mean * mean)
        return variance < threshold
    }

    /** Orders 4 arbitrary points into TL, TR, BR, BL for perspective-safe rendering. */
    fun orderQuad(points: List<NormPoint>): CropQuad {
        if (points.size != 4) return CropQuad.FULL_SAFE
        val sortedBySum = points.sortedBy { it.x + it.y }
        val sortedByDiff = points.sortedBy { it.y - it.x }
        return CropQuad(
            topLeft = sortedBySum.first().clamped(),
            bottomRight = sortedBySum.last().clamped(),
            topRight = sortedByDiff.first().clamped(),
            bottomLeft = sortedByDiff.last().clamped(),
        )
    }

    fun distance(a: NormPoint, b: NormPoint): Float {
        val dx = abs(a.x - b.x)
        val dy = abs(a.y - b.y)
        return max(dx, dy) + 0.4f * min(dx, dy)
    }
}
