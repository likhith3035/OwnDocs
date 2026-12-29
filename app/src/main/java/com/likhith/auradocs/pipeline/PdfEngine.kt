package com.likhith.auradocs.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.likhith.auradocs.data.ScanPage
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Fully offline PDF studio engine combining:
 * - Android native [PdfDocument] & [PdfRenderer] for ultra-fast scan export & exact-KB PDFs
 * - Apache 2.0 PDFBox-Android for lossless multi-PDF merge & split/extract
 */
object PdfEngine {

    fun init(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    /** Exports scanned pages as a clean A4 PDF, optionally enforcing an exact total KB limit. */
    suspend fun exportPagesToPdf(
        pages: List<ScanPage>,
        outFile: File,
        targetMaxKb: Int? = null,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val perPageTargetKb = targetMaxKb?.let { max ->
            ((max - 4) / pages.size.coerceAtLeast(1)).coerceAtLeast(12)
        }
        try {
            pages.forEachIndexed { index, page ->
                val raw = BitmapFactory.decodeFile(page.processedPath) ?: return@forEachIndexed
                val compressed = if (perPageTargetKb != null) {
                    val c = ExactKbCompressor.compressToTargetKb(raw, perPageTargetKb)
                    val decoded = BitmapFactory.decodeByteArray(c.bytes, 0, c.bytes.size) ?: raw
                    if (decoded !== raw) raw.recycle()
                    decoded
                } else {
                    raw
                }
                val pageInfo = PdfDocument.PageInfo.Builder(
                    PortalPresets.A4_WIDTH_PT,
                    PortalPresets.A4_HEIGHT_PT,
                    index + 1,
                ).create()
                val pdfPage = doc.startPage(pageInfo)
                drawBitmapFitA4(pdfPage.canvas, compressed, marginPt = 18f)
                doc.finishPage(pdfPage)
                compressed.recycle()
            }
            FileOutputStream(outFile).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        outFile
    }

    /**
     * Builds the signature AuraDocs ID Card 1-Page Print Sheet:
     * places front + back centered on 1 A4 page at **exact real-world ISO ID-1 size (85.6 × 54 mm)**.
     */
    suspend fun exportIdCardA4Pdf(
        frontPage: ScanPage,
        backPage: ScanPage?,
        outFile: File,
        cutGuide: Boolean = true,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            val info = PdfDocument.PageInfo.Builder(
                PortalPresets.A4_WIDTH_PT,
                PortalPresets.A4_HEIGHT_PT,
                1,
            ).create()
            val pdfPage = doc.startPage(info)
            val canvas = pdfPage.canvas
            canvas.drawColor(Color.WHITE)

            val cardW = PortalPresets.idCardWidthPt()
            val cardH = PortalPresets.idCardHeightPt()
            val centerX = PortalPresets.A4_WIDTH_PT / 2f
            val left = centerX - cardW / 2f
            val gap = 42f
            val totalH = if (backPage != null) cardH * 2f + gap else cardH
            val firstTop = (PortalPresets.A4_HEIGHT_PT - totalH) / 2f

            val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }

            BitmapFactory.decodeFile(frontPage.processedPath)?.let { bmp ->
                val rect = RectF(left, firstTop, left + cardW, firstTop + cardH)
                canvas.drawBitmap(bmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                if (cutGuide) canvas.drawRect(rect, guidePaint)
                bmp.recycle()
            }

            backPage?.let { bp ->
                BitmapFactory.decodeFile(bp.processedPath)?.let { bmp ->
                    val top2 = firstTop + cardH + gap
                    val rect = RectF(left, top2, left + cardW, top2 + cardH)
                    canvas.drawBitmap(bmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                    if (cutGuide) canvas.drawRect(rect, guidePaint)
                    bmp.recycle()
                }
            }

            doc.finishPage(pdfPage)
            FileOutputStream(outFile).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        outFile
    }

    /**
     * Builds a **4 × 6 inch printable Passport Photo Sheet PDF** with **8 crisp photos**
     * (35 × 45 mm real physical size) + light cut-guide hairlines — saves ₹100 at photo studios!
     */
    suspend fun exportPassportSheet4x6Pdf(
        page: ScanPage,
        outFile: File,
        cols: Int = 4,
        rows: Int = 2,
    ): File = withContext(Dispatchers.IO) {
        val mmToPt = 72f / 25.4f
        // Landscape 6 × 4 inch sheet = 432 × 288 pt
        val sheetW = (6f * 72f).roundToInt()
        val sheetH = (4f * 72f).roundToInt()
        val photoW = 35f * mmToPt
        val photoH = 45f * mmToPt
        val gap = 6f
        val totalW = cols * photoW + (cols - 1) * gap
        val totalH = rows * photoH + (rows - 1) * gap
        val startX = (sheetW - totalW) / 2f
        val startY = (sheetH - totalH) / 2f

        val doc = PdfDocument()
        try {
            val info = PdfDocument.PageInfo.Builder(sheetW, sheetH, 1).create()
            val pdfPage = doc.startPage(info)
            val canvas = pdfPage.canvas
            canvas.drawColor(Color.WHITE)

            val raw = BitmapFactory.decodeFile(page.processedPath) ?: error("Could not read photo")
            val fitted = ExactKbCompressor.fitCenterWhiteCanvas(raw, 413, 531)
            raw.recycle()

            val guide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                style = Paint.Style.STROKE
                strokeWidth = 0.6f
            }
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val left = startX + c * (photoW + gap)
                    val top = startY + r * (photoH + gap)
                    val rect = RectF(left, top, left + photoW, top + photoH)
                    canvas.drawBitmap(fitted, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                    canvas.drawRect(rect, guide)
                }
            }
            fitted.recycle()
            doc.finishPage(pdfPage)
            FileOutputStream(outFile).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        outFile
    }

    /** Losslessly merges multiple user-selected PDFs via PDFBox-Android. */
    suspend fun mergePdfUris(context: Context, uris: List<Uri>, outFile: File): File = withContext(Dispatchers.IO) {
        init(context)
        val tempInputs = mutableListOf<File>()
        try {
            val merger = PDFMergerUtility()
            merger.destinationFileName = outFile.absolutePath
            uris.forEachIndexed { idx, uri ->
                val tmp = File(context.cacheDir, "merge_in_${idx}_${System.currentTimeMillis()}.pdf")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmp).use { out -> input.copyTo(out) }
                } ?: error("Cannot read selected PDF #${idx + 1}")
                tempInputs.add(tmp)
                merger.addSource(tmp)
            }
            merger.mergeDocuments(null)
        } finally {
            tempInputs.forEach { runCatching { it.delete() } }
        }
        outFile
    }

    /** Extracts a 1-based inclusive page range (e.g. "1-3,5") from a PDF into a fresh file. */
    suspend fun extractPdfPages(
        context: Context,
        sourceUri: Uri,
        oneBasedPages: List<Int>,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        init(context)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            PDDocument.load(input).use { src ->
                PDDocument().use { dst ->
                    oneBasedPages.distinct()
                        .filter { it in 1..src.numberOfPages }
                        .forEach { pageNum ->
                            dst.addPage(src.getPage(pageNum - 1))
                        }
                    dst.save(outFile)
                }
            }
        } ?: error("Could not open PDF")
        outFile
    }

    /** Renders all pages of a PDF into high-res PNG/JPG files using native Android [PdfRenderer]. */
    suspend fun pdfToImages(
        context: Context,
        sourceUri: Uri,
        outDir: File,
    ): List<File> = withContext(Dispatchers.IO) {
        outDir.mkdirs()
        val tempPdf = File(context.cacheDir, "pdf2img_${System.currentTimeMillis()}.pdf")
        val results = mutableListOf<File>()
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempPdf).use { out -> input.copyTo(out) }
            } ?: return@withContext emptyList()
            ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val imgFile = File(outDir, "page_${i + 1}.jpg")
                            FileOutputStream(imgFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                            bmp.recycle()
                            results.add(imgFile)
                        }
                    }
                }
            }
        } finally {
            runCatching { tempPdf.delete() }
        }
        results
    }

    /**
     * Compresses any external PDF (e.g. a huge 8 MB WhatsApp PDF) down to a target total KB budget
     * completely offline using native [PdfRenderer] + [ExactKbCompressor] + [PdfDocument].
     */
    suspend fun compressExternalPdf(
        context: Context,
        sourceUri: Uri,
        targetMaxKb: Int,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        val tempPdf = File(context.cacheDir, "compress_in_${System.currentTimeMillis()}.pdf")
        val outDoc = PdfDocument()
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempPdf).use { out -> input.copyTo(out) }
            } ?: error("Could not read PDF")
            ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount.coerceAtLeast(1)
                    val perPageKb = ((targetMaxKb - 8) / count).coerceAtLeast(16)
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val scale = if (targetMaxKb <= 300) 1.5f else 2.0f
                            val rw = (page.width * scale).roundToInt().coerceIn(480, 1800)
                            val rh = (page.height * scale).roundToInt().coerceIn(640, 2400)
                            val bmp = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val compressed = ExactKbCompressor.compressToTargetKb(bmp, perPageKb)
                            bmp.recycle()
                            val decoded = BitmapFactory.decodeByteArray(compressed.bytes, 0, compressed.bytes.size)
                            if (decoded != null) {
                                val info = PdfDocument.PageInfo.Builder(
                                    PortalPresets.A4_WIDTH_PT,
                                    PortalPresets.A4_HEIGHT_PT,
                                    i + 1,
                                ).create()
                                val pdfPage = outDoc.startPage(info)
                                drawBitmapFitA4(pdfPage.canvas, decoded, marginPt = 10f)
                                outDoc.finishPage(pdfPage)
                                decoded.recycle()
                            }
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
            runCatching { tempPdf.delete() }
        }
        outFile
    }

    /**
     * Encrypts any PDF locally with **AES-256** password protection via PDFBox-Android.
     * Supports optional print-only restrictions (disables copying/editing/extraction).
     */
    suspend fun lockPdf(
        context: Context,
        sourceUri: Uri,
        password: String,
        printOnly: Boolean,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        init(context)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            lockPdfStream(input, password, printOnly, outFile)
        } ?: error("Could not read PDF")
        outFile
    }

    /** Stream-level AES-256 PDF locker (pure helper for unit tests). */
    fun lockPdfStream(
        input: java.io.InputStream,
        password: String,
        printOnly: Boolean,
        outFile: File,
    ): File {
        require(password.isNotEmpty()) { "Password cannot be empty" }
        PDDocument.load(input).use { doc ->
            val ap = AccessPermission().apply {
                setCanPrint(true)
                if (printOnly) {
                    setCanExtractContent(false)
                    setCanModify(false)
                    setCanModifyAnnotations(false)
                    setCanAssembleDocument(false)
                    setCanFillInForm(false)
                }
            }
            // Use a distinct owner password so opening with the user password strictly enforces printOnly permissions
            val ownerPassword = if (printOnly) java.util.UUID.randomUUID().toString() else password
            val policy = StandardProtectionPolicy(ownerPassword, password, ap).apply {
                encryptionKeyLength = 256
                permissions = ap
            }
            doc.protect(policy)
            doc.save(outFile)
        }
        return outFile
    }

    /** Unlocks a password-protected PDF (e.g. e-Aadhaar, bank statement) locally with zero upload. */
    suspend fun unlockPdf(
        context: Context,
        sourceUri: Uri,
        password: String,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        init(context)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            unlockPdfStream(input, password, outFile)
        } ?: error("Could not read PDF")
        outFile
    }

    /** Stream-level PDF unlocker (pure helper for unit tests). */
    fun unlockPdfStream(
        input: java.io.InputStream,
        password: String,
        outFile: File,
    ): File {
        PDDocument.load(input, password).use { doc ->
            doc.isAllSecurityToBeRemoved = true
            doc.save(outFile)
        }
        return outFile
    }

    /**
     * Exports a **Searchable PDF** embedding an invisible ASCII text layer from each page's
     * cached [ScanPage.ocrText] so users can Ctrl+F / select words inside scanned notes!
     */
    suspend fun exportSearchablePdf(
        context: Context,
        pages: List<ScanPage>,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        init(context)
        PDDocument().use { doc ->
            pages.forEach { page ->
                val bmp = BitmapFactory.decodeFile(page.processedPath) ?: return@forEach
                val pdPage = PDPage(PDRectangle.A4)
                doc.addPage(pdPage)

                val pageW = pdPage.mediaBox.width
                val pageH = pdPage.mediaBox.height
                val margin = 18f
                val availW = pageW - margin * 2f
                val availH = pageH - margin * 2f
                val scale = min(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val drawX = (pageW - drawW) / 2f
                val drawY = (pageH - drawH) / 2f

                val pdImage = JPEGFactory.createFromImage(doc, bmp, 0.88f)
                bmp.recycle()

                PDPageContentStream(doc, pdPage).use { cs ->
                    cs.drawImage(pdImage, drawX, drawY, drawW, drawH)
                    // Embed invisible searchable text layer (clean ASCII safe for standard Helvetica font)
                    val safeLines = page.ocrText
                        .lines()
                        .map { line -> line.filter { ch -> ch.code in 32..126 }.trim() }
                        .filter { it.isNotEmpty() }
                    if (safeLines.isNotEmpty()) {
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA, 9f)
                        cs.setRenderingMode(RenderingMode.NEITHER)
                        cs.newLineAtOffset(drawX + 4f, drawY + drawH - 12f)
                        val stepY = (drawH - 24f) / safeLines.size.coerceAtLeast(1)
                        safeLines.forEachIndexed { idx, txt ->
                            if (idx > 0) cs.newLineAtOffset(0f, -stepY.coerceIn(7f, 16f))
                            runCatching { cs.showText(txt.take(120)) }
                        }
                        cs.endText()
                    }
                }
            }
            doc.save(outFile)
        }
        outFile
    }

    /** Parses friendly range syntax like "1-3, 5, 7-8" safely. */
    fun parsePageRanges(spec: String, maxPages: Int = Int.MAX_VALUE): List<Int> {
        val out = LinkedHashSet<Int>()
        spec.split(",").forEach { part ->
            val trimmed = part.trim()
            if (trimmed.isEmpty()) return@forEach
            if (trimmed.contains("-")) {
                val bounds = trimmed.split("-").mapNotNull { it.trim().toIntOrNull() }
                if (bounds.size == 2) {
                    val a = bounds[0].coerceAtLeast(1)
                    val b = bounds[1].coerceAtMost(maxPages)
                    for (p in a..b) out.add(p)
                }
            } else {
                trimmed.toIntOrNull()?.takeIf { it in 1..maxPages }?.let { out.add(it) }
            }
        }
        return out.toList()
    }

    private fun drawBitmapFitA4(canvas: Canvas, bmp: Bitmap, marginPt: Float) {
        canvas.drawColor(Color.WHITE)
        val availW = PortalPresets.A4_WIDTH_PT - marginPt * 2f
        val availH = PortalPresets.A4_HEIGHT_PT - marginPt * 2f
        val scale = min(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
        val dw = (bmp.width * scale).roundToInt()
        val dh = (bmp.height * scale).roundToInt()
        val left = (PortalPresets.A4_WIDTH_PT - dw) / 2
        val top = (PortalPresets.A4_HEIGHT_PT - dh) / 2
        canvas.drawBitmap(
            bmp,
            null,
            Rect(left, top, left + dw, top + dh),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
    }
}
