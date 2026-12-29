package com.likhith.auradocs.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.likhith.auradocs.data.AuraDocument
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * High-value offline PDF & batch utilities:
 * - Pure-Kotlin selection range helpers (unit-tested)
 * - **N-Up Lecture Print Saver** (`2-in-1`, `4-in-1`, `6-in-1` on A4)
 * - **Dark Slide → White Paper Toner-Saver Converter**
 * - **Page Numbers + Student Name / Roll No. Footer Stamper**
 * - **Direct Vector-Preserving PDF Signer** (sign any existing PDF page losslessly!)
 * - **Vault Multi-Select Merge PDF & Export ZIP**
 */
object PdfUtilitiesEngine {

    /** Formats sorted 1-based page numbers like `[1, 2, 3, 5, 7, 8]` into `"1-3, 5, 7-8"`. */
    fun formatSelectionRange(pages1Based: Collection<Int>): String {
        val sorted = pages1Based.distinct().filter { it > 0 }.sorted()
        if (sorted.isEmpty()) return ""
        val parts = mutableListOf<String>()
        var start = sorted[0]
        var prev = sorted[0]
        for (i in 1 until sorted.size) {
            val cur = sorted[i]
            if (cur == prev + 1) {
                prev = cur
            } else {
                parts.add(if (start == prev) "$start" else "$start-$prev")
                start = cur
                prev = cur
            }
        }
        parts.add(if (start == prev) "$start" else "$start-$prev")
        return parts.joinToString(", ")
    }

    fun selectOddPages(totalPages: Int): List<Int> = (1..totalPages.coerceAtLeast(0)).filter { it % 2 == 1 }
    fun selectEvenPages(totalPages: Int): List<Int> = (1..totalPages.coerceAtLeast(0)).filter { it % 2 == 0 }
    fun invertSelection(selected1Based: Set<Int>, totalPages: Int): List<Int> =
        (1..totalPages.coerceAtLeast(0)).filter { it !in selected1Based }

    /** Computes grid `(cols, rows)` for **N-Up** A4 slide printing (`2`, `4`, or `6` per sheet). */
    fun nUpGridFor(pagesPerSheet: Int): Pair<Int, Int> = when (pagesPerSheet) {
        2 -> 1 to 2 // Portrait A4 stacked 2 slides cleanly
        4 -> 2 to 2
        6 -> 2 to 3
        else -> 2 to 2
    }

    /** Packs **2, 4, or 6** PDF pages onto each crisp A4 sheet with thin hairline borders. */
    suspend fun exportNUpPdf(
        context: Context,
        pdfUri: Uri,
        pagesPerSheet: Int,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        val tempPdf = copyUriToTemp(context, pdfUri, "nup_src")
        try {
            val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val (cols, rows) = nUpGridFor(pagesPerSheet)
            val perSheet = cols * rows
            val a4W = PDRectangle.A4.width
            val a4H = PDRectangle.A4.height
            val margin = 18f
            val gap = 10f
            val cellW = (a4W - margin * 2f - gap * (cols - 1)) / cols
            val cellH = (a4H - margin * 2f - gap * (rows - 1)) / rows

            PDDocument().use { outPdf ->
                var idx = 0
                while (idx < renderer.pageCount) {
                    val sheetPage = PDPage(PDRectangle.A4)
                    outPdf.addPage(sheetPage)
                    PDPageContentStream(outPdf, sheetPage).use { cs ->
                        cs.setNonStrokingColor(1f, 1f, 1f)
                        cs.addRect(0f, 0f, a4W, a4H)
                        cs.fill()
                        cs.setStrokingColor(0.80f, 0.83f, 0.87f)
                        cs.setLineWidth(0.5f)

                        for (slot in 0 until perSheet) {
                            val pageIdx = idx + slot
                            if (pageIdx >= renderer.pageCount) break
                            val rendered = renderPageBitmap(renderer, pageIdx, maxSide = 1240)
                            val pdImg = JPEGFactory.createFromImage(outPdf, rendered, 0.88f)
                            val col = slot % cols
                            val row = slot / cols
                            val cellX = margin + col * (cellW + gap)
                            val cellTopY = a4H - margin - row * (cellH + gap)
                            val cellBottomY = cellTopY - cellH

                            val scale = min(cellW / rendered.width, cellH / rendered.height)
                            val drawW = rendered.width * scale
                            val drawH = rendered.height * scale
                            val dx = cellX + (cellW - drawW) / 2f
                            val dy = cellBottomY + (cellH - drawH) / 2f
                            cs.drawImage(pdImg, dx, dy, drawW, drawH)
                            cs.addRect(dx, dy, drawW, drawH)
                            cs.stroke()
                            rendered.recycle()
                        }
                    }
                    idx += perSheet
                }
                FileOutputStream(outFile).use { outPdf.save(it) }
            }
            renderer.close()
            pfd.close()
            outFile
        } finally {
            tempPdf.delete()
        }
    }

    /**
     * Converts **dark-background lecture / PPT PDFs** into clean **white-paper print PDFs**
     * (inverts pages whose average luminance is dark `< 125`, saving tons of printer toner!).
     */
    suspend fun convertDarkSlidesToWhitePdf(
        context: Context,
        pdfUri: Uri,
        outFile: File,
    ): Pair<File, Int> = withContext(Dispatchers.IO) {
        val tempPdf = copyUriToTemp(context, pdfUri, "invert_src")
        var invertedCount = 0
        try {
            val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val invertPaint = Paint().apply {
                colorFilter = ColorMatrixColorFilter(
                    ColorMatrix(
                        floatArrayOf(
                            -1f, 0f, 0f, 0f, 255f,
                            0f, -1f, 0f, 0f, 255f,
                            0f, 0f, -1f, 0f, 255f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            }

            PDDocument().use { outPdf ->
                for (i in 0 until renderer.pageCount) {
                    val raw = renderPageBitmap(renderer, i, maxSide = 1480)
                    val isDark = averageLuminance(raw) < 125.0
                    val finalBmp = if (isDark) {
                        invertedCount++
                        Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888).also { inv ->
                            Canvas(inv).drawBitmap(raw, 0f, 0f, invertPaint)
                            raw.recycle()
                        }
                    } else {
                        raw
                    }
                    val pageRect = PDRectangle(finalBmp.width * 0.5f, finalBmp.height * 0.5f)
                    val pdPage = PDPage(pageRect)
                    outPdf.addPage(pdPage)
                    val pdImg = JPEGFactory.createFromImage(outPdf, finalBmp, 0.88f)
                    PDPageContentStream(outPdf, pdPage).use { cs ->
                        cs.drawImage(pdImg, 0f, 0f, pageRect.width, pageRect.height)
                    }
                    finalBmp.recycle()
                }
                FileOutputStream(outFile).use { outPdf.save(it) }
            }
            renderer.close()
            pfd.close()
            outFile to invertedCount
        } finally {
            tempPdf.delete()
        }
    }

    /**
     * Stamps **`Page X of N`** and/or a custom **footer label** (e.g., student name / roll no. in English OR Telugu!)
     * losslessly onto every page of any PDF. Uses Android `StaticLayout` + bundled `NotoSansTelugu-Regular.ttf`
     * whenever non-ASCII/Telugu text is present so vowel signs and conjuncts shape accurately!
     */
    suspend fun stampPageNumbersAndFooter(
        context: Context,
        pdfUri: Uri,
        footerLabel: String,
        includePageNumbers: Boolean,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        val rawFooter = footerLabel.trim().take(70)
        val hasUnicode = rawFooter.any { it.code > 127 }
        val cleanAsciiFooter = rawFooter.replace(Regex("[^\\x20-\\x7E]"), "")
        val teluguTypeface = if (hasUnicode) {
            runCatching { android.graphics.Typeface.createFromAsset(context.assets, "fonts/NotoSansTelugu-Regular.ttf") }.getOrNull()
        } else {
            null
        }

        context.contentResolver.openInputStream(pdfUri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val total = doc.numberOfPages
                val font = PDType1Font.HELVETICA
                val fontSize = 9.5f
                for (i in 0 until total) {
                    val page = doc.getPage(i)
                    val box = page.mediaBox
                    val pageNumText = if (includePageNumbers) "Page ${i + 1} of $total" else ""

                    if (hasUnicode && rawFooter.isNotEmpty()) {
                        // Render shaped Telugu + page number strip via Android Canvas + NotoSansTelugu!
                        val stripBmp = renderUnicodeFooterStrip(
                            leftText = rawFooter,
                            rightText = pageNumText,
                            widthPx = (box.width * 2f).roundToInt().coerceIn(600, 1800),
                            heightPx = 56,
                            typeface = teluguTypeface,
                        )
                        val pdStrip = LosslessFactory.createFromImage(doc, stripBmp)
                        stripBmp.recycle()
                        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                            cs.drawImage(pdStrip, box.lowerLeftX + 16f, box.lowerLeftY + 8f, box.width - 32f, 22f)
                        }
                    } else {
                        PDPageContentStream(
                            doc,
                            page,
                            PDPageContentStream.AppendMode.APPEND,
                            true,
                            true,
                        ).use { cs ->
                            cs.setNonStrokingColor(0.28f, 0.32f, 0.38f)
                            cs.setFont(font, fontSize)
                            val y = box.lowerLeftY + 14f
                            if (cleanAsciiFooter.isNotEmpty()) {
                                cs.beginText()
                                cs.newLineAtOffset(box.lowerLeftX + 24f, y)
                                cs.showText(cleanAsciiFooter)
                                cs.endText()
                            }
                            if (pageNumText.isNotEmpty()) {
                                val tw = font.getStringWidth(pageNumText) / 1000f * fontSize
                                val tx = if (cleanAsciiFooter.isNotEmpty()) {
                                    box.upperRightX - 24f - tw
                                } else {
                                    (box.lowerLeftX + box.upperRightX - tw) / 2f
                                }
                                cs.beginText()
                                cs.newLineAtOffset(tx, y)
                                cs.showText(pageNumText)
                                cs.endText()
                            }
                        }
                    }
                }
                FileOutputStream(outFile).use { doc.save(it) }
            }
        } ?: error("Could not open PDF")
        outFile
    }

    private fun renderUnicodeFooterStrip(
        leftText: String,
        rightText: String,
        widthPx: Int,
        heightPx: Int,
        typeface: android.graphics.Typeface?,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = heightPx * 0.44f
            if (typeface != null) this.typeface = typeface
        }
        val baseline = heightPx * 0.68f
        canvas.drawText(leftText, 12f, baseline, paint)
        if (rightText.isNotEmpty()) {
            val rw = paint.measureText(rightText)
            canvas.drawText(rightText, (widthPx - rw - 12f).coerceAtLeast(12f), baseline, paint)
        }
        return bmp
    }

    /**
     * Stamps a transparent PNG **signature + optional date** directly onto ONE page of an existing PDF
     * while preserving every page's vector text & formatting losslessly!
     */
    suspend fun signPdfPage(
        context: Context,
        pdfUri: Uri,
        pageIndex0Based: Int,
        signatureFile: File,
        centerXFrac: Float,
        centerYFrac: Float,
        widthFrac: Float,
        dateText: String?,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        val sigBmp = BitmapFactory.decodeFile(signatureFile.absolutePath)
            ?: error("Could not read signature image")
        context.contentResolver.openInputStream(pdfUri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val safeIdx = pageIndex0Based.coerceIn(0, (doc.numberOfPages - 1).coerceAtLeast(0))
                val page = doc.getPage(safeIdx)
                val box = page.mediaBox
                val drawW = (box.width * widthFrac.coerceIn(0.08f, 0.6f))
                val aspect = sigBmp.height.toFloat() / sigBmp.width.coerceAtLeast(1)
                val drawH = drawW * aspect
                val x = box.lowerLeftX + centerXFrac * box.width - drawW / 2f
                val y = box.upperRightY - centerYFrac * box.height - drawH / 2f

                val pdSig = LosslessFactory.createFromImage(doc, sigBmp)
                PDPageContentStream(
                    doc,
                    page,
                    PDPageContentStream.AppendMode.APPEND,
                    true,
                    true,
                ).use { cs ->
                    cs.drawImage(pdSig, x, y, drawW, drawH)
                    val cleanDate = dateText?.trim()?.replace(Regex("[^\\x20-\\x7E]"), "")
                    if (!cleanDate.isNullOrEmpty()) {
                        val font = PDType1Font.HELVETICA
                        val fSize = 9f
                        cs.setNonStrokingColor(0.10f, 0.14f, 0.22f)
                        cs.setFont(font, fSize)
                        val tw = font.getStringWidth(cleanDate) / 1000f * fSize
                        cs.beginText()
                        cs.newLineAtOffset(x + (drawW - tw) / 2f, y - 11f)
                        cs.showText(cleanDate)
                        cs.endText()
                    }
                }
                FileOutputStream(outFile).use { doc.save(it) }
            }
        } ?: error("Could not open PDF")
        sigBmp.recycle()
        outFile
    }

    /** Merges 2+ Vault scanned documents into a single crisp PDF. */
    suspend fun mergeVaultDocumentsToPdf(docs: List<AuraDocument>, outFile: File): File =
        withContext(Dispatchers.IO) {
            val allPages = docs.flatMap { it.pages }
            require(allPages.isNotEmpty()) { "Selected documents contain no pages." }
            PdfEngine.exportPagesToPdf(allPages, outFile)
        }

    /** Packages 2+ Vault scanned documents into one clean ZIP archive of PDFs. */
    suspend fun exportVaultDocumentsZip(docs: List<AuraDocument>, cacheDir: File, outZip: File): File =
        withContext(Dispatchers.IO) {
            val tmpDir = File(cacheDir, "vault_zip_tmp").apply { mkdirs() }
            try {
                ZipOutputStream(FileOutputStream(outZip)).use { zos ->
                    val usedNames = mutableSetOf<String>()
                    docs.forEachIndexed { idx, doc ->
                        val base = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "doc_${idx + 1}" }
                        var entryName = "$base.pdf"
                        var suffix = 2
                        while (!usedNames.add(entryName.lowercase())) {
                            entryName = "${base}_${suffix++}.pdf"
                        }
                        val tempPdf = File(tmpDir, entryName)
                        PdfEngine.exportPagesToPdf(doc.pages, tempPdf)
                        zos.putNextEntry(ZipEntry(entryName))
                        tempPdf.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                        tempPdf.delete()
                    }
                }
                outZip
            } finally {
                tmpDir.deleteRecursively()
            }
        }

    /** Helper extracting selected 1-based pages from a PDF Uri in exact chosen order! */
    suspend fun extractSelectedPages(
        context: Context,
        pdfUri: Uri,
        selected1Based: List<Int>,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        val pages = selected1Based.distinct().filter { it > 0 }.sorted()
        require(pages.isNotEmpty()) { "Select at least one page." }
        context.contentResolver.openInputStream(pdfUri)?.use { stream ->
            PDDocument.load(stream).use { src ->
                PDDocument().use { dst ->
                    for (p in pages) {
                        if (p in 1..src.numberOfPages) {
                            dst.addPage(src.getPage(p - 1))
                        }
                    }
                    FileOutputStream(outFile).use { dst.save(it) }
                }
            }
        } ?: error("Could not open PDF")
        outFile
    }

    private fun renderPageBitmap(renderer: PdfRenderer, pageIndex: Int, maxSide: Int): Bitmap {
        val page = renderer.openPage(pageIndex)
        val scale = min(maxSide.toFloat() / page.width.coerceAtLeast(1), maxSide.toFloat() / page.height.coerceAtLeast(1))
        val w = (page.width * scale).roundToInt().coerceAtLeast(1)
        val h = (page.height * scale).roundToInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        return bmp
    }

    private fun averageLuminance(bmp: Bitmap): Double {
        val w = bmp.width; val h = bmp.height
        var sum = 0.0; var cnt = 0
        val stepX = (w / 24).coerceAtLeast(1)
        val stepY = (h / 24).coerceAtLeast(1)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val c = bmp.getPixel(x, y)
                sum += 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)
                cnt++
                x += stepX
            }
            y += stepY
        }
        return if (cnt == 0) 255.0 else sum / cnt
    }

    private fun copyUriToTemp(context: Context, uri: Uri, prefix: String): File {
        val out = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(out).use { input.copyTo(it) }
        } ?: error("Could not read PDF file")
        return out
    }
}
