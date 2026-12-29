package com.likhith.auradocs

import com.likhith.auradocs.docx.DocAlign
import com.likhith.auradocs.docx.DocBlock
import com.likhith.auradocs.docx.DocBlockType
import com.likhith.auradocs.docx.DocxCodec
import com.likhith.auradocs.docx.WordDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DocxCodecTest {

    @Test
    fun writeAndReadDocx_roundTripsHeadingsStylesListsAndTables() {
        val doc = WordDocument(
            title = "BTech Resume",
            blocks = listOf(
                DocBlock(type = DocBlockType.TITLE, text = "KAMI LIKHITH", align = DocAlign.CENTER, bold = true),
                DocBlock(type = DocBlockType.HEADING2, text = "EDUCATION", bold = true),
                DocBlock(type = DocBlockType.PARAGRAPH, text = "Final year B.Tech CSE student.", italic = true, underline = true),
                DocBlock(type = DocBlockType.BULLET, text = "Built AuraDocs offline"),
                DocBlock(type = DocBlockType.CHECKLIST, text = "Deploy Play Store AAB", checked = true),
                DocBlock(
                    type = DocBlockType.TABLE,
                    tableRows = listOf(
                        listOf("Degree", "CGPA"),
                        listOf("B.Tech", "8.6"),
                    ),
                ),
            ),
        )
        val tmp = File.createTempFile("auradocs_test_", ".docx")
        try {
            DocxCodec.writeDocx(doc, tmp)
            assertTrue(tmp.exists() && tmp.length() > 300L)

            val parsed = tmp.inputStream().use { DocxCodec.readDocx(it, "fallback") }
            assertEquals("KAMI LIKHITH", parsed.title)
            assertTrue(parsed.blocks.any { it.type == DocBlockType.BULLET && it.text.contains("AuraDocs") })
            assertTrue(parsed.blocks.any { it.type == DocBlockType.CHECKLIST && it.checked })
            val table = parsed.blocks.first { it.type == DocBlockType.TABLE }
            assertEquals(2, table.tableRows.size)
            assertEquals("8.6", table.tableRows[1][1])
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun markdownCsvHtmlAndText_conversionsWorkCleanly() {
        val mdDoc = DocxCodec.fromMarkdown("Notes", "# Heading\n- First bullet\n- [x] Done task\nPlain line")
        assertTrue(mdDoc.blocks.any { it.type == DocBlockType.HEADING1 && it.text == "Heading" })
        assertTrue(mdDoc.blocks.any { it.type == DocBlockType.BULLET && it.text == "First bullet" })
        assertTrue(mdDoc.blocks.any { it.type == DocBlockType.CHECKLIST && it.checked })

        val csvDoc = DocxCodec.fromCsv("Marks", "Subject,Score\nDBMS,\"92, A+\"\nOS,88")
        val table = csvDoc.blocks.first { it.type == DocBlockType.TABLE }
        assertEquals(3, table.tableRows.size)
        assertEquals("92, A+", table.tableRows[1][1])

        val html = DocxCodec.toHtml(csvDoc)
        assertTrue(html.contains("<table>") && html.contains("DBMS"))

        val mdOut = DocxCodec.toMarkdown(mdDoc)
        assertTrue(mdOut.contains("# Heading") && mdOut.contains("- [x] Done task"))
    }
}
