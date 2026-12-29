package com.likhith.auradocs.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.likhith.auradocs.docx.DocBlock
import com.likhith.auradocs.docx.DocBlockType
import com.likhith.auradocs.docx.DocxCodec
import com.likhith.auradocs.docx.DocxToPdfRenderer
import com.likhith.auradocs.docx.WordDocument
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Unified offline **Conversion Matrix**:
 * - PDF (digital or scanned) → Editable Word (`.docx`) / TXT / Markdown / HTML
 * - PDF → Images (`JPG / PNG / WebP` at 150/200/300 DPI + page range + **Long Stitched Image**)
 * - Word (`.docx`) → PDF / TXT / Markdown / HTML
 * - Images → PDF / `.docx` / `JPG / PNG / WebP`
 * - TXT / Markdown / CSV → Editable Word (`.docx`) / PDF
 */
object ConversionEngine {

    /**
     * Converts any PDF to an editable [WordDocument].
     * Uses fast exact PDFBox text extraction first; if the PDF is scanned (empty text),
     * automatically falls back to offline ML Kit OCR per page!
     */
    suspend fun pdfToWordDocument(
        context: Context,
        sourceUri: Uri,
        titleFallback: String,
        useOcrIfScanned: Boolean = true,
    ): WordDocument = withContext(Dispatchers.IO) {
        PdfEngine.init(context)
        val layoutDoc = runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                LayoutAwarePdfExtractor.extractToWord(input, titleFallback)
            }
        }.getOrNull()

        if (layoutDoc != null && layoutDoc.wordCount() >= 5) {
            return@withContext layoutDoc
        }

        val extracted = runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                PDDocument.load(input).use { pd ->
                    val stripper = PDFTextStripper()
                    stripper.getText(pd).orEmpty().trim()
                }
            }.orEmpty()
        }.getOrDefault("")

        if (extracted.length >= 25) {
            return@withContext textToStructuredWord(titleFallback, extracted)
        }

        if (!useOcrIfScanned) {
            return@withContext WordDocument(
                title = titleFallback,
                blocks = listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = extracted.ifBlank { "(No embedded text found — enable OCR for scanned PDFs.)" })),
            )
        }

        // Scanned PDF fallback: render pages & run offline ML Kit OCR
        val tempPdf = File(context.cacheDir, "p2w_${System.currentTimeMillis()}.pdf")
        val blocks = mutableListOf<DocBlock>()
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempPdf).use { out -> input.copyTo(out) }
            } ?: error("Could not read PDF")
            ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { p ->
                            val bmp = Bitmap.createBitmap(
                                (p.width * 1.8f).roundToInt().coerceIn(720, 1800),
                                (p.height * 1.8f).roundToInt().coerceIn(960, 2400),
                                Bitmap.Config.ARGB_8888,
                            )
                            Canvas(bmp).drawColor(Color.WHITE)
                            p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val pageText = runCatching { OcrEngine.recognizeBitmap(bmp, OcrScript.ENGLISH).fullText }.getOrDefault("")
                            bmp.recycle()
                            if (i > 0) blocks.add(DocBlock(type = DocBlockType.PAGE_BREAK))
                            if (pageText.isNotBlank()) {
                                blocks.addAll(textToStructuredWord("", pageText).blocks)
                            } else {
                                blocks.add(DocBlock(type = DocBlockType.PARAGRAPH, text = "[Page ${i + 1}: no readable text detected]"))
                            }
                        }
                    }
                }
            }
        } finally {
            runCatching { tempPdf.delete() }
        }
        WordDocument(
            title = titleFallback.removeSuffix(".pdf").removeSuffix(".PDF"),
            blocks = blocks.ifEmpty { listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")) },
        )
    }

    /** Converts a PDF into JPG / PNG / WebP images at chosen DPI, or stitches pages into one long vertical image. */
    suspend fun pdfToImagesFormatted(
        context: Context,
        sourceUri: Uri,
        format: OutputImageFormat,
        dpiScale: Float,
        pageRangeSpec: String,
        stitchLongImage: Boolean,
        outDir: File,
    ): List<File> = withContext(Dispatchers.IO) {
        outDir.mkdirs()
        val tempPdf = File(context.cacheDir, "p2imgf_${System.currentTimeMillis()}.pdf")
        val bitmaps = mutableListOf<Bitmap>()
        val results = mutableListOf<File>()
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempPdf).use { out -> input.copyTo(out) }
            } ?: return@withContext emptyList()

            ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val indices = if (pageRangeSpec.isBlank()) {
                        (0 until renderer.pageCount).toList()
                    } else {
                        PdfEngine.parsePageRanges(pageRangeSpec, renderer.pageCount).map { it - 1 }
                    }.ifEmpty { (0 until renderer.pageCount).toList() }

                    indices.forEach { idx ->
                        renderer.openPage(idx).use { p ->
                            val rw = (p.width * dpiScale).roundToInt().coerceIn(600, 2200)
                            val rh = (p.height * dpiScale).roundToInt().coerceIn(800, 3000)
                            val bmp = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            if (stitchLongImage) {
                                // Keep height bounded for memory safety when stitching up to 8 pages
                                bitmaps.add(bmp)
                            } else {
                                val f = File(outDir, "page_${idx + 1}.${format.extension}")
                                val bytes = CompressionEngine.encodeImageBytes(bmp, format, 92)
                                FileOutputStream(f).use { it.write(bytes) }
                                bmp.recycle()
                                results.add(f)
                            }
                        }
                    }
                }
            }

            if (stitchLongImage && bitmaps.isNotEmpty()) {
                val targetW = bitmaps.maxOf { it.width }.coerceAtMost(1400)
                val scaledHeights = bitmaps.map { (it.height * (targetW.toFloat() / it.width)).roundToInt() }
                val totalH = scaledHeights.sum().coerceAtMost(12000)
                val stitched = Bitmap.createBitmap(targetW, totalH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(stitched)
                canvas.drawColor(Color.WHITE)
                var y = 0
                bitmaps.forEachIndexed { idx, b ->
                    val sh = scaledHeights[idx]
                    if (y + sh <= totalH) {
                        val sb = Bitmap.createScaledBitmap(b, targetW, sh, true)
                        canvas.drawBitmap(sb, 0f, y.toFloat(), null)
                        if (sb !== b) sb.recycle()
                        y += sh
                    }
                    b.recycle()
                }
                val f = File(outDir, "stitched_long.${format.extension}")
                FileOutputStream(f).use { it.write(CompressionEngine.encodeImageBytes(stitched, format, 90)) }
                stitched.recycle()
                results.add(f)
            }
        } finally {
            runCatching { tempPdf.delete() }
        }
        results
    }

    /** Embeds multiple gallery photos directly into an editable Word (`.docx`) document. */
    suspend fun imagesToWordDocument(
        title: String,
        imageFiles: List<File>,
    ): WordDocument = withContext(Dispatchers.IO) {
        val blocks = buildList {
            add(DocBlock(type = DocBlockType.TITLE, text = title.ifBlank { "Image Report" }, bold = true))
            imageFiles.forEachIndexed { idx, file ->
                if (idx > 0) add(DocBlock(type = DocBlockType.PAGE_BREAK))
                add(DocBlock(type = DocBlockType.IMAGE, imagePath = file.absolutePath))
            }
        }
        WordDocument(title = title.ifBlank { "Image Report" }, blocks = blocks)
    }

    /** Converts raw PDF extracted text cleanly into titled paragraphs & bullet blocks. */
    fun textToStructuredWord(title: String, rawText: String): WordDocument {
        val blocks = mutableListOf<DocBlock>()
        rawText.replace("\r\n", "\n").split(Regex("\n\\s*\n")).forEach { para ->
            val clean = para.trim()
            if (clean.isEmpty()) return@forEach
            val firstLine = clean.lines().first().trim()
            when {
                firstLine.startsWith("•") || firstLine.startsWith("- ") -> {
                    clean.lines().forEach { l ->
                        val t = l.trim().removePrefix("•").removePrefix("-").trim()
                        if (t.isNotEmpty()) blocks.add(DocBlock(type = DocBlockType.BULLET, text = t))
                    }
                }
                clean.length <= 58 && !clean.contains('.') && clean == clean.uppercase() -> {
                    blocks.add(DocBlock(type = DocBlockType.HEADING2, text = clean, bold = true))
                }
                else -> blocks.add(DocBlock(type = DocBlockType.PARAGRAPH, text = clean))
            }
        }
        return WordDocument(
            title = title.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "Converted PDF" },
            blocks = blocks.ifEmpty { listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")) },
        )
    }

    suspend fun exportWordToPdf(doc: WordDocument, outFile: File): File =
        DocxToPdfRenderer.renderToPdf(doc, outFile)

    suspend fun exportWordToDocx(doc: WordDocument, outFile: File): File = withContext(Dispatchers.IO) {
        DocxCodec.writeDocx(doc, outFile)
    }
}
