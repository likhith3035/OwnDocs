package com.likhith.auradocs.pipeline

import android.graphics.Bitmap
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * **Smart Text-Preserving PDF Compressor** powered by PDFBox-Android (0 KB extra bloat).
 * Walks every page's `PDResources` (including nested `PDFormXObject`s), downsamples and
 * re-encodes ONLY embedded images — leaving all vector text, fonts, hyperlinks, and Ctrl+F
 * searchability 100% intact! Recycles bitmaps immediately to avoid OOM on 50+ page PDFs.
 */
object SmartPdfCompressor {

    data class SmartResult(
        val outFile: File,
        val imagesRecompressed: Int,
        val textPreserved: Boolean,
        val pageCount: Int,
    )

    fun compressPreservingText(
        inputPdfFile: File,
        outFile: File,
        level: PdfCompressionLevel,
        grayscale: Boolean,
    ): SmartResult {
        val (maxDim, jpegQ) = when (level) {
            PdfCompressionLevel.EXTREME -> 1100 to 0.42f
            PdfCompressionLevel.BALANCED -> 1500 to 0.65f
            PdfCompressionLevel.HIGH_QUALITY -> 2100 to 0.82f
            PdfCompressionLevel.EXACT_KB -> 1350 to 0.58f
        }
        var recompressed = 0
        var pageCount = 0
        PDDocument.load(inputPdfFile).use { doc ->
            pageCount = doc.numberOfPages
            val visitedForms = HashSet<Int>()
            for (page in doc.pages) {
                val res = page.resources ?: continue
                recompressed += compressResources(doc, res, maxDim, jpegQ, grayscale, visitedForms)
            }
            doc.save(outFile)
        }
        return SmartResult(
            outFile = outFile,
            imagesRecompressed = recompressed,
            textPreserved = true,
            pageCount = pageCount,
        )
    }

    private fun compressResources(
        doc: PDDocument,
        resources: PDResources,
        maxDim: Int,
        jpegQ: Float,
        grayscale: Boolean,
        visitedForms: MutableSet<Int>,
    ): Int {
        var count = 0
        val names: List<COSName> = resources.xObjectNames?.toList().orEmpty()
        for (name in names) {
            val xObj = runCatching { resources.getXObject(name) }.getOrNull() ?: continue
            when (xObj) {
                is PDImageXObject -> {
                    val did = runCatching {
                        val raw = xObj.image ?: return@runCatching false
                        // Skip tiny icons/masks (<120 px) — not worth recompressing
                        if (raw.width < 120 && raw.height < 120) {
                            raw.recycle()
                            return@runCatching false
                        }
                        val scaled = downscaleIfNeeded(raw, maxDim)
                        if (scaled !== raw) raw.recycle()
                        val working = if (grayscale) {
                            val g = CompressionEngine.toGrayscale(scaled)
                            scaled.recycle()
                            g
                        } else scaled
                        val newImg = JPEGFactory.createFromImage(doc, working, jpegQ)
                        working.recycle()
                        resources.put(name, newImg)
                        true
                    }.getOrDefault(false)
                    if (did) count++
                }
                is PDFormXObject -> {
                    val key = System.identityHashCode(xObj.cosObject)
                    if (visitedForms.add(key)) {
                        val nested = xObj.resources ?: continue
                        count += compressResources(doc, nested, maxDim, jpegQ, grayscale, visitedForms)
                    }
                }
            }
        }
        return count
    }

    private fun downscaleIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val largest = max(src.width, src.height)
        if (largest <= maxDim) return src
        val scale = maxDim.toFloat() / largest.toFloat()
        val w = max(64, (src.width * scale).roundToInt())
        val h = max(64, (src.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
