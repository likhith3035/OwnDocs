package com.likhith.auradocs

import com.likhith.auradocs.pipeline.PdfEngine
import com.likhith.auradocs.pipeline.PortalPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortalPresetsTest {

    @Test
    fun idCardDimensions_matchIso7810InPoints() {
        val wPt = PortalPresets.idCardWidthPt()
        val hPt = PortalPresets.idCardHeightPt()
        assertEquals(242.65f, wPt, 0.1f)
        assertEquals(153.07f, hPt, 0.1f)
    }

    @Test
    fun parsePageRanges_handlesMixedSpecsSafely() {
        assertEquals(listOf(1, 2, 3, 5, 7, 8), PdfEngine.parsePageRanges("1-3, 5, 7-8"))
        assertTrue(PdfEngine.parsePageRanges("abc, -").isEmpty())
    }
}
