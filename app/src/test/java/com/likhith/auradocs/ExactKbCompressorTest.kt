package com.likhith.auradocs

import com.likhith.auradocs.pipeline.ExactKbCompressor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExactKbCompressorTest {

    @Test
    fun findBestQuality_returnsHighestQualityUnderTarget() {
        // Monotonic synthetic size model: quality * 1000 bytes
        val q = ExactKbCompressor.findBestQuality(targetMaxBytes = 50_000) { it * 1000 }
        assertEquals(50, q)
    }

    @Test
    fun findBestQuality_returnsNullWhenMinQualityTooLarge() {
        val q = ExactKbCompressor.findBestQuality(targetMaxBytes = 10_000) { it * 1000 }
        assertNull(q)
    }

    @Test
    fun findBestQuality_capsAtMaxQuality() {
        val q = ExactKbCompressor.findBestQuality(targetMaxBytes = 500_000) { it * 1000 }
        assertEquals(95, q)
    }
}
