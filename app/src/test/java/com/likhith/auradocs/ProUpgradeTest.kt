package com.likhith.auradocs

import com.likhith.auradocs.docx.DocAlign
import com.likhith.auradocs.docx.DocBlock
import com.likhith.auradocs.docx.DocBlockType
import com.likhith.auradocs.docx.DocxCodec
import com.likhith.auradocs.docx.InlineMarkupParser
import com.likhith.auradocs.docx.WordDocument
import com.likhith.auradocs.pipeline.LayoutAwarePdfExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProUpgradeTest {

    @Test
    fun inlineMarkupParser_splitsMixedBoldItalicUnderlineAndStrike() {
        val runs = InlineMarkupParser.parseRuns("Hello **world**, *fast* __clean__ ~~old~~!")
        assertTrue(runs.any { it.text == "world" && it.bold && !it.italic })
        assertTrue(runs.any { it.text == "fast" && it.italic && !it.bold })
        assertTrue(runs.any { it.text == "clean" && it.underline })
        assertTrue(runs.any { it.text == "old" && it.strikethrough })
    }

    @Test
    fun docxCodec_roundTripsHeadersFootersAndInlineRuns() {
        val doc = WordDocument(
            title = "Pro Report",
            headerText = "AuraDocs Lab Report",
            footerText = "Confidential Draft",
            blocks = listOf(
                DocBlock(type = DocBlockType.PARAGRAPH, text = "This is **very important** text."),
            ),
        )
        val tmp = File.createTempFile("auradocs_hdr_", ".docx")
        try {
            DocxCodec.writeDocx(doc, tmp)
            val parsed = tmp.inputStream().use { DocxCodec.readDocx(it, "fallback") }
            assertEquals("AuraDocs Lab Report", parsed.headerText)
            assertEquals("Confidential Draft", parsed.footerText)
            assertTrue(parsed.blocks.first().bold)
            assertTrue(parsed.blocks.first().text.contains("very important"))
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun layoutAwareExtractor_detectsTitlesAlignmentBulletsAndTables() {
        val lines = listOf(
            LayoutAwarePdfExtractor.PdfLine("RESUME", 22f, 250f, 345f, 595f, true, false, 0, 40f),
            LayoutAwarePdfExtractor.PdfLine("EDUCATION", 14f, 40f, 140f, 595f, true, false, 0, 90f),
            LayoutAwarePdfExtractor.PdfLine("Body sentence one.", 10f, 40f, 300f, 595f, false, false, 0, 120f),
            LayoutAwarePdfExtractor.PdfLine("Body sentence two.", 10f, 40f, 300f, 595f, false, false, 0, 140f),
            LayoutAwarePdfExtractor.PdfLine("Degree   Year   CGPA", 10f, 40f, 320f, 595f, false, false, 0, 170f),
            LayoutAwarePdfExtractor.PdfLine("B.Tech   2027   8.6", 10f, 40f, 320f, 595f, false, false, 0, 190f),
            LayoutAwarePdfExtractor.PdfLine("• Kotlin Android", 10f, 40f, 200f, 595f, false, false, 1, 50f),
        )
        val blocks = LayoutAwarePdfExtractor.classifyLinesToBlocks(lines)
        assertEquals(DocBlockType.TITLE, blocks[0].type)
        assertEquals(DocAlign.CENTER, blocks[0].align)
        assertEquals(DocBlockType.HEADING1, blocks[1].type)
        assertTrue(blocks.any { it.type == DocBlockType.TABLE && it.tableRows.size == 2 })
        assertTrue(blocks.any { it.type == DocBlockType.PAGE_BREAK })
        assertTrue(blocks.any { it.type == DocBlockType.BULLET && it.text == "Kotlin Android" })
    }
}
