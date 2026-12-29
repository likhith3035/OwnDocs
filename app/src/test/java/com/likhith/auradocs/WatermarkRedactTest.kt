package com.likhith.auradocs

import com.likhith.auradocs.data.RedactBox
import com.likhith.auradocs.data.ScanPage
import com.likhith.auradocs.data.WatermarkConfig
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkRedactTest {

    @Test
    fun redactBox_normalizesReversedAndOutOfBoundsCoordinates() {
        val box = RedactBox(
            id = "r1",
            leftFrac = 1.4f,
            topFrac = 0.8f,
            rightFrac = -0.2f,
            bottomFrac = 0.25f,
        ).normalized()

        assertEquals(0f, box.leftFrac, 0.0001f)
        assertEquals(1f, box.rightFrac, 0.0001f)
        assertEquals(0.25f, box.topFrac, 0.0001f)
        assertEquals(0.8f, box.bottomFrac, 0.0001f)
    }

    @Test
    fun scanPage_roundTripsRedactionsAndWatermarkJson() {
        val page = ScanPage(
            id = "p1",
            originalPath = "/orig.jpg",
            processedPath = "/proc.jpg",
            redactions = listOf(RedactBox("r1", 0.1f, 0.2f, 0.5f, 0.35f)),
            watermark = WatermarkConfig(text = "ONLY FOR KYC", opacity = 0.3f, includeDate = true),
        )
        val encoded = Json.encodeToString(page)
        val decoded = Json.decodeFromString<ScanPage>(encoded)

        assertEquals(1, decoded.redactions.size)
        assertEquals("r1", decoded.redactions.first().id)
        assertNotNull(decoded.watermark)
        assertEquals("ONLY FOR KYC", decoded.watermark?.text)
        assertTrue(decoded.watermark?.includeDate == true)
    }
}
