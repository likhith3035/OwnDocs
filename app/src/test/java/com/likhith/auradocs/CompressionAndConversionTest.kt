package com.likhith.auradocs

import com.likhith.auradocs.pipeline.CompressionEngine
import com.likhith.auradocs.pipeline.CompressionSummary
import com.likhith.auradocs.pipeline.ConversionEngine
import com.likhith.auradocs.docx.DocBlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class CompressionAndConversionTest {

    @Test
    fun compressionSummary_calculatesSavedPercentAccurately() {
        val sum = CompressionSummary(File("out.pdf"), 1_000_000L, 200_000L, "application/pdf", "Balanced")
        assertEquals(80, sum.savedPercent)
        val zero = CompressionSummary(File("out.pdf"), 0L, 0L, "application/pdf", "Empty")
        assertEquals(0, zero.savedPercent)
    }

    @Test
    fun zipCreateAndExtract_roundTripsAndBlocksZipSlip() {
        val src = File.createTempFile("azip_src_", ".txt").apply { writeText("hello auradocs") }
        val zip = File.createTempFile("azip_out_", ".zip")
        val dest = java.nio.file.Files.createTempDirectory("azip_dest_").toFile()
        try {
            CompressionEngine.createZipFromFiles(listOf(src), zip)
            val extracted = zip.inputStream().use { CompressionEngine.extractZip(it, dest) }
            assertEquals(1, extracted.size)
            assertEquals("hello auradocs", extracted.first().readText())

            // Craft malicious zip-slip entry and verify it is ignored
            val evilZip = File.createTempFile("azip_evil_", ".zip")
            ZipOutputStream(evilZip.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("../../evil.txt"))
                zos.write("bad".toByteArray())
                zos.closeEntry()
            }
            val safeOut = evilZip.inputStream().use { CompressionEngine.extractZip(it, dest) }
            assertTrue(safeOut.isEmpty())
            evilZip.delete()
        } finally {
            src.delete()
            zip.delete()
            dest.deleteRecursively()
        }
    }

    @Test
    fun textToStructuredWord_detectsHeadingsAndBullets() {
        val doc = ConversionEngine.textToStructuredWord(
            "Sample.pdf",
            "SUMMARY\n\nThis is a clean paragraph.\n\n- Bullet one\n- Bullet two",
        )
        assertEquals("Sample", doc.title)
        assertTrue(doc.blocks.any { it.type == DocBlockType.HEADING2 && it.text == "SUMMARY" })
        assertEquals(2, doc.blocks.count { it.type == DocBlockType.BULLET })
    }
}
