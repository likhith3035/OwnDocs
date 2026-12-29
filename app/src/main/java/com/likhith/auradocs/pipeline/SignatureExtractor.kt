package com.likhith.auradocs.pipeline

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/**
 * Turns a photographed pen signature on white paper into a crisp transparent-background PNG,
 * preserving natural blue/black ink while cleanly stripping shadows and paper texture.
 */
object SignatureExtractor {

    fun extractTransparentInk(source: Bitmap, threshold: Int = 185): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        val out = IntArray(pixels.size)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val lum = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
                if (lum >= threshold) {
                    out[idx] = Color.TRANSPARENT
                } else {
                    val inkStrength = ((threshold - lum).toFloat() / max(1, threshold)).coerceIn(0f, 1f)
                    val alpha = (min(1f, inkStrength * 1.9f) * 255f).toInt().coerceIn(0, 255)
                    // Deepen ink slightly so it reads sharply over printed forms
                    out[idx] = Color.argb(alpha, (r * 0.72f).toInt(), (g * 0.72f).toInt(), (b * 0.85f).toInt())
                    if (alpha > 45) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }
        }

        val full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        full.setPixels(out, 0, w, 0, 0, w, h)
        if (maxX <= minX || maxY <= minY) return full

        val pad = max(8, min(w, h) / 40)
        val cx = (minX - pad).coerceAtLeast(0)
        val cy = (minY - pad).coerceAtLeast(0)
        val cw = (maxX + pad - cx).coerceAtMost(w - cx)
        val ch = (maxY + pad - cy).coerceAtMost(h - cy)
        val cropped = Bitmap.createBitmap(full, cx, cy, cw, ch)
        if (cropped !== full) full.recycle()
        return cropped
    }
}
