package com.likhith.auradocs.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class OutputImageFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPG", "jpg", "image/jpeg"),
    WEBP("WebP", "webp", "image/webp"),
    PNG("PNG", "png", "image/png"),
}

enum class PdfCompressionLevel(val label: String, val subtitle: String, val dpiScale: Float, val quality: Int) {
    EXTREME("Extreme", "Smallest size for strict portals", 1.15f, 45),
    BALANCED("Balanced", "Sharp text + 70–85% smaller", 1.55f, 68),
    HIGH_QUALITY("Print HQ", "Crisp 200+ DPI for printing", 2.0f, 84),
    EXACT_KB("Exact KB", "Hit a custom KB limit", 1.5f, 70),
}

data class CompressionSummary(
    val outFile: File,
    val originalBytes: Long,
    val compressedBytes: Long,
    val mimeType: String,
    val details: String,
) {
    val savedPercent: Int
        get() = if (originalBytes <= 0L) 0 else {
            (((originalBytes - compressedBytes) * 100f) / originalBytes).roundToInt().coerceIn(0, 99)
        }
}

/**
 * Full offline **Compression Studio** engine:
 * - PDF compression (Extreme / Balanced / Print HQ / Exact Target KB + optional Grayscale)
 * - Image compression (`JPG / WebP / PNG`, quality slider, max px, Exact Target KB, Grayscale)
 * - Batch image compress → single ZIP or individual files
 * - Safe ZIP creator / extractor (zip-slip protected)
 */
object CompressionEngine {

    fun toGrayscale(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val cm = ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        Canvas(out).drawBitmap(source, 0f, 0f, paint)
        return out
    }

    @Suppress("DEPRECATION")
    fun encodeImageBytes(bitmap: Bitmap, format: OutputImageFormat, quality: Int): ByteArray {
        val q = quality.coerceIn(10, 100)
        val baos = ByteArrayOutputStream()
        val compressFmt = when (format) {
            OutputImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
            OutputImageFormat.PNG -> Bitmap.CompressFormat.PNG
            OutputImageFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
        }
        bitmap.compress(compressFmt, q, baos)
        return baos.toByteArray()
    }

    fun getUriSize(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L
    }.getOrDefault(0L).coerceAtLeast(0L)

    suspend fun compressImageUri(
        context: Context,
        uri: Uri,
        format: OutputImageFormat,
        quality: Int,
        maxDimension: Int?,
        targetMaxKb: Int?,
        grayscale: Boolean,
        outFile: File,
        exactWidthPx: Int? = null,
        exactHeightPx: Int? = null,
    ): CompressionSummary = withContext(Dispatchers.IO) {
        val origSize = getUriSize(context, uri)
        val decodeCap = if (exactWidthPx != null && exactHeightPx != null) {
            max(maxDimension ?: 2400, max(exactWidthPx, exactHeightPx))
        } else {
            maxDimension ?: 2400
        }
        val raw = ImageFilters.decodeUprightBitmap(context, uri, maxDimension = decodeCap)
            ?: error("Could not decode image")
        val sized = if (exactWidthPx != null && exactHeightPx != null) {
            val fit = ExactKbCompressor.fitCenterWhiteCanvas(raw, exactWidthPx.coerceIn(40, 4000), exactHeightPx.coerceIn(40, 4000))
            raw.recycle()
            fit
        } else {
            raw
        }
        val working = if (grayscale) {
            val g = toGrayscale(sized); sized.recycle(); g
        } else sized

        val bytes = when {
            targetMaxKb != null && format != OutputImageFormat.PNG -> {
                val targetBytes = (targetMaxKb.coerceAtLeast(10) * 1024) - 512
                val bestQ = ExactKbCompressor.findBestQuality(targetBytes) { q ->
                    encodeImageBytes(working, format, q).size
                } ?: 15
                encodeImageBytes(working, format, bestQ)
            }
            else -> encodeImageBytes(working, format, quality)
        }
        val dims = "${working.width}×${working.height} px"
        working.recycle()
        FileOutputStream(outFile).use { it.write(bytes) }
        CompressionSummary(
            outFile = outFile,
            originalBytes = max(origSize, outFile.length()),
            compressedBytes = outFile.length(),
            mimeType = format.mimeType,
            details = "${format.label} · $dims" + if (grayscale) " · Grayscale" else "",
        )
    }

    suspend fun batchCompressImagesToZip(
        context: Context,
        uris: List<Uri>,
        format: OutputImageFormat,
        quality: Int,
        maxDimension: Int?,
        targetMaxKb: Int?,
        grayscale: Boolean,
        outZip: File,
        exactWidthPx: Int? = null,
        exactHeightPx: Int? = null,
    ): CompressionSummary = withContext(Dispatchers.IO) {
        var origTotal = 0L
        val tempFiles = mutableListOf<File>()
        try {
            uris.forEachIndexed { idx, uri ->
                origTotal += getUriSize(context, uri)
                val tmp = File(context.cacheDir, "bcomp_${idx}_${System.currentTimeMillis()}.${format.extension}")
                compressImageUri(context, uri, format, quality, maxDimension, targetMaxKb, grayscale, tmp, exactWidthPx, exactHeightPx)
                tempFiles.add(tmp)
            }
            createZipFromFiles(tempFiles, outZip)
        } finally {
            tempFiles.forEach { runCatching { it.delete() } }
        }
        CompressionSummary(
            outFile = outZip,
            originalBytes = max(origTotal, outZip.length()),
            compressedBytes = outZip.length(),
            mimeType = "application/zip",
            details = "${uris.size} image(s) → ${format.label} ZIP",
        )
    }

    suspend fun compressPdfWithOptions(
        context: Context,
        sourceUri: Uri,
        level: PdfCompressionLevel,
        targetMaxKb: Int?,
        grayscale: Boolean,
        outFile: File,
    ): CompressionSummary = withContext(Dispatchers.IO) {
        PdfEngine.init(context)
        val origSize = getUriSize(context, sourceUri)
        val tempPdf = File(context.cacheDir, "copt_in_${System.currentTimeMillis()}.pdf")
        val smartOut = File(context.cacheDir, "copt_smart_${System.currentTimeMillis()}.pdf")
        val outDoc = PdfDocument()
        var pageCount = 0
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempPdf).use { out -> input.copyTo(out) }
            } ?: error("Could not read PDF")
            val realOrig = max(origSize, tempPdf.length())

            // Pass 1: Smart Text-Preserving Compression (downsamples/recompresses embedded images ONLY — keeps Ctrl+F!)
            val smart = runCatching {
                SmartPdfCompressor.compressPreservingText(tempPdf, smartOut, level, grayscale)
            }.getOrNull()
            val meetsExactTarget = level != PdfCompressionLevel.EXACT_KB ||
                targetMaxKb == null ||
                (smart != null && smart.outFile.length() <= targetMaxKb * 1024L)
            val smartImproved = smart != null && smart.outFile.exists() && smart.outFile.length() < realOrig && smart.imagesRecompressed > 0

            if (smart != null && smartImproved && meetsExactTarget) {
                smart.outFile.copyTo(outFile, overwrite = true)
                return@withContext CompressionSummary(
                    outFile = outFile,
                    originalBytes = realOrig,
                    compressedBytes = outFile.length(),
                    mimeType = "application/pdf",
                    details = "${level.label} · ${smart.pageCount}p · Text preserved (${smart.imagesRecompressed} img)",
                )
            }

            // Pass 2: Rasterize fallback for ultra-strict Exact-KB limits or heavy vector PDFs
            ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount.coerceAtLeast(1)
                    val perPageKb = if (level == PdfCompressionLevel.EXACT_KB && targetMaxKb != null) {
                        ((targetMaxKb - 8) / pageCount).coerceAtLeast(14)
                    } else null

                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { p ->
                            val rw = (p.width * level.dpiScale).roundToInt().coerceIn(480, 2000)
                            val rh = (p.height * level.dpiScale).roundToInt().coerceIn(640, 2600)
                            val raw = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                            Canvas(raw).drawColor(Color.WHITE)
                            p.render(raw, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val working = if (grayscale) {
                                val g = toGrayscale(raw); raw.recycle(); g
                            } else raw

                            val jpgBytes = if (perPageKb != null) {
                                ExactKbCompressor.compressToTargetKb(working, perPageKb).bytes
                            } else {
                                ExactKbCompressor.encodeJpeg(working, level.quality)
                            }
                            working.recycle()

                            val decoded = BitmapFactory.decodeByteArray(jpgBytes, 0, jpgBytes.size)
                            if (decoded != null) {
                                val info = PdfDocument.PageInfo.Builder(
                                    PortalPresets.A4_WIDTH_PT,
                                    PortalPresets.A4_HEIGHT_PT,
                                    i + 1,
                                ).create()
                                val pdfPage = outDoc.startPage(info)
                                pdfPage.canvas.drawColor(Color.WHITE)
                                val availW = PortalPresets.A4_WIDTH_PT - 16f
                                val availH = PortalPresets.A4_HEIGHT_PT - 16f
                                val sc = minOf(availW / decoded.width, availH / decoded.height)
                                val dw = (decoded.width * sc).roundToInt()
                                val dh = (decoded.height * sc).roundToInt()
                                val left = (PortalPresets.A4_WIDTH_PT - dw) / 2
                                val top = (PortalPresets.A4_HEIGHT_PT - dh) / 2
                                pdfPage.canvas.drawBitmap(decoded, null, Rect(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG))
                                outDoc.finishPage(pdfPage)
                                decoded.recycle()
                            }
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { outDoc.writeTo(it) }
            // Keep smart text-preserved output if it was actually smaller than rasterized!
            if (smart != null && smart.outFile.exists() && smart.outFile.length() < outFile.length()) {
                smart.outFile.copyTo(outFile, overwrite = true)
                return@withContext CompressionSummary(
                    outFile = outFile,
                    originalBytes = realOrig,
                    compressedBytes = outFile.length(),
                    mimeType = "application/pdf",
                    details = "${level.label} · ${smart.pageCount}p · Text preserved",
                )
            }
            CompressionSummary(
                outFile = outFile,
                originalBytes = realOrig,
                compressedBytes = outFile.length(),
                mimeType = "application/pdf",
                details = "${level.label} · ${pageCount}p" + if (grayscale) " · Grayscale" else "",
            )
        } finally {
            outDoc.close()
            runCatching { tempPdf.delete() }
            runCatching { smartOut.delete() }
        }
    }

    /** Creates a standard ZIP archive from files. */
    fun createZipFromFiles(files: List<File>, outZip: File): File {
        ZipOutputStream(FileOutputStream(outZip)).use { zos ->
            files.forEach { f ->
                if (f.exists() && f.isFile) {
                    zos.putNextEntry(ZipEntry(f.name))
                    f.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
        return outZip
    }

    /** Safely extracts a ZIP stream with strict zip-slip path traversal protection. */
    fun extractZip(input: InputStream, destDir: File): List<File> {
        destDir.mkdirs()
        val canonicalRoot = destDir.canonicalPath
        val extracted = mutableListOf<File>()
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val dst = File(destDir, entry.name)
                    if (dst.canonicalPath.startsWith(canonicalRoot + File.separator)) {
                        dst.parentFile?.mkdirs()
                        FileOutputStream(dst).use { zis.copyTo(it) }
                        extracted.add(dst)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return extracted
    }
}
