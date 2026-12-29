package com.likhith.auradocs

import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.data.ScanPage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrSearchTest {

    @Test
    fun matchesQuery_findsDocumentsByTitleFolderAndOcrText() {
        val doc = AuraDocument(
            id = "d1",
            title = "Scan 01",
            mode = DocMode.CERTIFICATE,
            folder = "BTech Certs",
            pages = listOf(
                ScanPage(
                    id = "p1",
                    originalPath = "",
                    processedPath = "",
                    ocrText = "Bachelor of Technology Computer Science Provisional Certificate",
                ),
            ),
            createdAtMs = 0L,
            updatedAtMs = 0L,
        )
        assertTrue(doc.matchesQuery("scan"))
        assertTrue(doc.matchesQuery("btech"))
        assertTrue(doc.matchesQuery("provisional"))
        assertFalse(doc.matchesQuery("aadhaar"))
    }
}
