package com.likhith.auradocs.docx

import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import com.likhith.auradocs.pipeline.PortalPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Renders a [WordDocument] cleanly into a paginated A4 PDF using native Android [PdfDocument] + [StaticLayout]
 * (handles word-wrapping, headings, bold/italic/underline/strike, lists, tables, images, and page numbers).
 */
object DocxToPdfRenderer {
    private const val MARGIN = 44f
    private const val FOOTER_RESERVE = 28f

    suspend fun renderToPdf(doc: WordDocument, outFile: File, unicodeTypeface: Typeface? = null): File = withContext(Dispatchers.IO) {
        val pageW = PortalPresets.A4_WIDTH_PT
        val pageH = PortalPresets.A4_HEIGHT_PT
        val contentW = (pageW - MARGIN * 2f).toInt()
        val maxY = pageH - MARGIN - FOOTER_RESERVE

        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas: Canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        var y = MARGIN

        fun finishCurrentPage() {
            if (doc.headerText.isNotBlank()) {
                val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.GRAY
                    textSize = 8.5f
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(doc.headerText, pageW - MARGIN, 24f, hp)
            }
            drawPageNumber(canvas, pageW, pageH, pageNum, doc.footerText)
            pdf.finishPage(page)
        }

        fun newPage() {
            finishCurrentPage()
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            y = MARGIN
        }

        var numberedIdx = 1
        try {
            for (block in doc.blocks) {
                if (block.type != DocBlockType.NUMBERED) numberedIdx = 1
                when (block.type) {
                    DocBlockType.PAGE_BREAK -> {
                        newPage()
                    }
                    DocBlockType.DIVIDER -> {
                        if (y + 16f > maxY) newPage()
                        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.LTGRAY
                            strokeWidth = 1f
                        }
                        canvas.drawLine(MARGIN, y + 6f, pageW - MARGIN, y + 6f, linePaint)
                        y += 16f
                    }
                    DocBlockType.IMAGE -> {
                        val path = block.imagePath ?: continue
                        val bmp = BitmapFactory.decodeFile(path) ?: continue
                        val maxImgH = 260f
                        val scale = min(contentW / bmp.width.toFloat(), maxImgH / bmp.height.toFloat()).coerceAtMost(1.2f)
                        val dw = bmp.width * scale
                        val dh = bmp.height * scale
                        if (y + dh + 12f > maxY && y > MARGIN + 10f) newPage()
                        val left = MARGIN + (contentW - dw) / 2f
                        canvas.drawBitmap(bmp, null, RectF(left, y, left + dw, y + dh), Paint(Paint.FILTER_BITMAP_FLAG))
                        bmp.recycle()
                        y += dh + 12f
                    }
                    DocBlockType.TABLE -> {
                        val rows = block.tableRows
                        if (rows.isEmpty()) continue
                        val colCount = rows.maxOf { it.size }.coerceAtLeast(1)
                        val colW = contentW.toFloat() / colCount
                        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(148, 163, 184)
                            style = Paint.Style.STROKE
                            strokeWidth = 0.8f
                        }
                        val headerBg = Paint().apply { color = Color.rgb(241, 245, 249) }

                        rows.forEachIndexed { rIdx, row ->
                            val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.rgb(17, 24, 39)
                                textSize = 9.5f
                                typeface = Typeface.create(Typeface.DEFAULT, if (rIdx == 0) Typeface.BOLD else Typeface.NORMAL)
                            }
                            val layouts = (0 until colCount).map { cIdx ->
                                val txt = row.getOrNull(cIdx).orEmpty()
                                StaticLayout.Builder.obtain(txt, 0, txt.length, cellPaint, (colW - 10f).toInt().coerceAtLeast(24))
                                    .build()
                            }
                            val rowH = (layouts.maxOfOrNull { it.height } ?: 12) + 10f
                            if (y + rowH > maxY && y > MARGIN + 10f) newPage()

                            if (rIdx == 0) canvas.drawRect(MARGIN, y, MARGIN + contentW, y + rowH, headerBg)
                            for (cIdx in 0 until colCount) {
                                val cx = MARGIN + cIdx * colW
                                canvas.drawRect(cx, y, cx + colW, y + rowH, borderPaint)
                                canvas.save()
                                canvas.translate(cx + 5f, y + 5f)
                                layouts[cIdx].draw(canvas)
                                canvas.restore()
                            }
                            y += rowH
                        }
                        y += 10f
                    }
                    else -> {
                        val prefix = when (block.type) {
                            DocBlockType.BULLET -> "•  "
                            DocBlockType.NUMBERED -> "${numberedIdx++}.  "
                            DocBlockType.CHECKLIST -> if (block.checked) "☑  " else "☐  "
                            else -> ""
                        }
                        val (fontSize, defaultBold, spaceAfter) = when (block.type) {
                            DocBlockType.TITLE -> Triple(20f, true, 10f)
                            DocBlockType.HEADING1 -> Triple(16f, true, 8f)
                            DocBlockType.HEADING2 -> Triple(13.5f, true, 6f)
                            DocBlockType.HEADING3 -> Triple(11.5f, true, 5f)
                            else -> Triple(10.5f, false, 6f)
                        }
                        val styleFlag = when {
                            (block.bold || defaultBold) && block.italic -> Typeface.BOLD_ITALIC
                            block.bold || defaultBold -> Typeface.BOLD
                            block.italic -> Typeface.ITALIC
                            else -> Typeface.NORMAL
                        }
                        val baseFace = if (unicodeTypeface != null && block.text.any { it.code > 127 }) {
                            unicodeTypeface
                        } else {
                            Typeface.DEFAULT
                        }
                        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = block.colorHex.toInt()
                            textSize = fontSize
                            typeface = Typeface.create(baseFace, styleFlag)
                            isUnderlineText = block.underline
                            isStrikeThruText = block.strikethrough
                        }
                        val alignment = when (block.align) {
                            DocAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                            DocAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                            else -> Layout.Alignment.ALIGN_NORMAL
                        }
                        val full = prefix + block.text
                        val runs = InlineMarkupParser.parseRuns(
                            rawText = full,
                            baseBold = block.bold || defaultBold,
                            baseItalic = block.italic,
                            baseUnderline = block.underline,
                            baseStrike = block.strikethrough,
                        )
                        val spanned = SpannableStringBuilder()
                        runs.forEach { r ->
                            val start = spanned.length
                            spanned.append(r.text)
                            val end = spanned.length
                            if (end > start) {
                                val style = when {
                                    r.bold && r.italic -> Typeface.BOLD_ITALIC
                                    r.bold -> Typeface.BOLD
                                    r.italic -> Typeface.ITALIC
                                    else -> Typeface.NORMAL
                                }
                                if (style != Typeface.NORMAL) {
                                    spanned.setSpan(StyleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                }
                                if (r.underline) spanned.setSpan(UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                if (r.strikethrough) spanned.setSpan(StrikethroughSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                        }
                        val layout = StaticLayout.Builder.obtain(spanned, 0, spanned.length, tp, contentW)
                            .setAlignment(alignment)
                            .setLineSpacing(2f, 1.15f)
                            .build()
                        if (y + layout.height > maxY && y > MARGIN + 10f) newPage()
                        canvas.save()
                        canvas.translate(MARGIN, y)
                        layout.draw(canvas)
                        canvas.restore()
                        y += layout.height + spaceAfter
                    }
                }
            }
            finishCurrentPage()
            FileOutputStream(outFile).use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        outFile
    }

    private fun drawPageNumber(canvas: Canvas, pageW: Int, pageH: Int, pageNum: Int, footerText: String = "") {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GRAY
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        val label = if (footerText.isNotBlank()) "$footerText  ·  Page $pageNum" else "Page $pageNum"
        canvas.drawText(label, pageW / 2f, pageH - 18f, p)
    }
}
