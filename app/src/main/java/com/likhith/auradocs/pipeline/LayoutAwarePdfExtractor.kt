package com.likhith.auradocs.pipeline

import com.likhith.auradocs.docx.DocAlign
import com.likhith.auradocs.docx.DocBlock
import com.likhith.auradocs.docx.DocBlockType
import com.likhith.auradocs.docx.WordDocument
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.InputStream
import kotlin.math.abs

/**
 * **Coordinate- & Font-Aware PDF → Word (`.docx`) Layout Extractor** (0 KB extra bloat).
 * Uses PDFBox `TextPosition` coordinates, font sizes, and bold/italic flags to reconstruct:
 * - Real **Titles, H1, H2, H3** relative to body median font size
 * - **Bold / Italic** style detection
 * - **Left / Center / Right** alignment from horizontal geometry
 * - **Bullet / Numbered** lists & **columnar Tables**
 * - **Page Breaks** between PDF pages
 */
object LayoutAwarePdfExtractor {

    data class PdfLine(
        val text: String,
        val fontSize: Float,
        val xStart: Float,
        val xEnd: Float,
        val pageWidth: Float,
        val isBold: Boolean,
        val isItalic: Boolean,
        val pageIndex: Int,
        val yTop: Float,
    )

    fun extractToWord(input: InputStream, titleFallback: String): WordDocument {
        val lines = mutableListOf<PdfLine>()
        PDDocument.load(input).use { doc ->
            val pageCount = doc.numberOfPages
            for (pIdx in 0 until pageCount) {
                val pageWidth = doc.getPage(pIdx).mediaBox?.width ?: 595f
                val stripper = object : PDFTextStripper() {
                    init {
                        startPage = pIdx + 1
                        endPage = pIdx + 1
                        sortByPosition = true
                    }

                    override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                        val clean = text?.trim().orEmpty()
                        if (clean.isEmpty() || textPositions.isNullOrEmpty()) return
                        val first = textPositions.first()
                        val last = textPositions.last()
                        val maxFont = textPositions.maxOf { it.fontSizeInPt.takeIf { s -> s > 0f } ?: 10f }
                        val bold = textPositions.any { tp ->
                            val n = tp.font?.name?.lowercase().orEmpty()
                            n.contains("bold") || n.contains("black") || n.contains("heavy") || n.contains("semibold")
                        }
                        val italic = textPositions.any { tp ->
                            val n = tp.font?.name?.lowercase().orEmpty()
                            n.contains("italic") || n.contains("oblique")
                        }
                        lines.add(
                            PdfLine(
                                text = clean,
                                fontSize = maxFont,
                                xStart = first.xDirAdj,
                                xEnd = last.xDirAdj + last.widthDirAdj,
                                pageWidth = pageWidth,
                                isBold = bold,
                                isItalic = italic,
                                pageIndex = pIdx,
                                yTop = first.yDirAdj,
                            ),
                        )
                    }
                }
                stripper.getText(doc)
            }
        }
        val blocks = classifyLinesToBlocks(lines)
        val cleanTitle = blocks.firstOrNull { it.type == DocBlockType.TITLE || it.type == DocBlockType.HEADING1 }
            ?.text?.take(48)?.ifBlank { null }
            ?: titleFallback.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "Converted PDF" }
        return WordDocument(
            title = cleanTitle,
            blocks = blocks.ifEmpty { listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")) },
        )
    }

    /**
     * Pure JVM-testable converter transforming font- & coordinate-annotated [PdfLine]s into structured [DocBlock]s.
     */
    fun classifyLinesToBlocks(lines: List<PdfLine>): List<DocBlock> {
        if (lines.isEmpty()) return emptyList()
        val sortedSizes = lines.map { it.fontSize }.sorted()
        val bodyFontSize = sortedSizes[sortedSizes.size / 2].coerceAtLeast(8f)

        val blocks = mutableListOf<DocBlock>()
        var i = 0
        var lastPage = lines.first().pageIndex

        while (i < lines.size) {
            val line = lines[i]
            if (line.pageIndex != lastPage) {
                blocks.add(DocBlock(type = DocBlockType.PAGE_BREAK))
                lastPage = line.pageIndex
            }

            // Detect multi-column table runs (lines containing 2+ columns split by tabs or >=3 spaces)
            val cols = splitColumns(line.text)
            if (cols.size >= 2) {
                val tableRows = mutableListOf<List<String>>()
                var j = i
                while (j < lines.size && lines[j].pageIndex == line.pageIndex) {
                    val rowCols = splitColumns(lines[j].text)
                    if (rowCols.size >= 2) {
                        tableRows.add(rowCols)
                        j++
                    } else break
                }
                if (tableRows.size >= 2) {
                    val maxCols = tableRows.maxOf { it.size }
                    val normalized = tableRows.map { r -> if (r.size < maxCols) r + List(maxCols - r.size) { "" } else r }
                    blocks.add(DocBlock(type = DocBlockType.TABLE, tableRows = normalized))
                    i = j
                    continue
                }
            }

            val ratio = line.fontSize / bodyFontSize
            val align = inferAlignment(line)
            val trimmed = line.text.trim()

            when {
                trimmed.startsWith("•") || trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    blocks.add(
                        DocBlock(
                            type = DocBlockType.BULLET,
                            text = trimmed.removePrefix("•").removePrefix("-").removePrefix("*").trim(),
                            bold = line.isBold,
                            italic = line.isItalic,
                            align = align,
                        ),
                    )
                }
                Regex("^\\d+[.)]\\s+").containsMatchIn(trimmed) -> {
                    blocks.add(
                        DocBlock(
                            type = DocBlockType.NUMBERED,
                            text = trimmed.replaceFirst(Regex("^\\d+[.)]\\s+"), ""),
                            bold = line.isBold,
                            italic = line.isItalic,
                            align = align,
                        ),
                    )
                }
                ratio >= 1.48f -> blocks.add(
                    DocBlock(type = DocBlockType.TITLE, text = trimmed, bold = true, italic = line.isItalic, align = align),
                )
                ratio >= 1.26f -> blocks.add(
                    DocBlock(type = DocBlockType.HEADING1, text = trimmed, bold = true, italic = line.isItalic, align = align),
                )
                ratio >= 1.11f || (line.isBold && trimmed.length <= 56 && !trimmed.endsWith(".")) -> blocks.add(
                    DocBlock(type = DocBlockType.HEADING2, text = trimmed, bold = true, italic = line.isItalic, align = align),
                )
                else -> blocks.add(
                    DocBlock(type = DocBlockType.PARAGRAPH, text = trimmed, bold = line.isBold, italic = line.isItalic, align = align),
                )
            }
            i++
        }
        return blocks
    }

    private fun inferAlignment(line: PdfLine): DocAlign {
        val leftMargin = line.xStart
        val rightMargin = (line.pageWidth - line.xEnd).coerceAtLeast(0f)
        val width = (line.xEnd - line.xStart).coerceAtLeast(0f)
        if (width > line.pageWidth * 0.72f) return DocAlign.LEFT
        return when {
            leftMargin > line.pageWidth * 0.35f && rightMargin < line.pageWidth * 0.16f -> DocAlign.RIGHT
            abs(leftMargin - rightMargin) < line.pageWidth * 0.08f && leftMargin > line.pageWidth * 0.12f -> DocAlign.CENTER
            else -> DocAlign.LEFT
        }
    }

    private fun splitColumns(text: String): List<String> {
        val raw = if (text.contains('\t')) text.split('\t') else text.split(Regex("\\s{3,}|\\s*\\|\\s*"))
        return raw.map { it.trim() }.filter { it.isNotEmpty() }
    }
}
