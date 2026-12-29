package com.likhith.auradocs

import com.likhith.auradocs.data.CropQuad
import com.likhith.auradocs.data.NormPoint
import com.likhith.auradocs.engine.FallbackQuadDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackQuadDetectorTest {

    @Test
    fun expandWithSafeMargin_pushesCornersOutwardAndClamps() {
        val raw = CropQuad(
            topLeft = NormPoint(0.20f, 0.20f),
            topRight = NormPoint(0.80f, 0.20f),
            bottomRight = NormPoint(0.80f, 0.80f),
            bottomLeft = NormPoint(0.20f, 0.80f),
        )
        val expanded = FallbackQuadDetector.expandWithSafeMargin(raw, 0.02f)
        assertTrue(expanded.topLeft.x < raw.topLeft.x)
        assertTrue(expanded.topLeft.y < raw.topLeft.y)
        assertTrue(expanded.bottomRight.x > raw.bottomRight.x)
        assertTrue(expanded.bottomRight.y > raw.bottomRight.y)
    }

    @Test
    fun orderQuad_returnsCorrectCornerOrdering() {
        val unordered = listOf(
            NormPoint(0.9f, 0.9f),
            NormPoint(0.1f, 0.1f),
            NormPoint(0.1f, 0.9f),
            NormPoint(0.9f, 0.1f),
        )
        val ordered = FallbackQuadDetector.orderQuad(unordered)
        assertEquals(NormPoint(0.1f, 0.1f), ordered.topLeft)
        assertEquals(NormPoint(0.9f, 0.1f), ordered.topRight)
        assertEquals(NormPoint(0.9f, 0.9f), ordered.bottomRight)
        assertEquals(NormPoint(0.1f, 0.9f), ordered.bottomLeft)
    }
}
