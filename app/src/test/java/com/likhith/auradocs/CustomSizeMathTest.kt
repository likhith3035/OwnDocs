package com.likhith.auradocs

import com.likhith.auradocs.pipeline.CustomSizeMath
import com.likhith.auradocs.pipeline.SizeUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class CustomSizeMathTest {

    @Test
    fun cmToPxConvertsAt300DpiAccurately() {
        // 3.5 × 4.5 cm = standard Indian passport size (413 × 531 px @ 300 DPI)
        val (w, h) = CustomSizeMath.resolvePx(3.5f, 4.5f, SizeUnit.CM, dpi = 300)
        assertEquals(413, w)
        assertEquals(531, h)
    }

    @Test
    fun pxUnitClampsSafely() {
        val (w, h) = CustomSizeMath.resolvePx(240f, 320f, SizeUnit.PX)
        assertEquals(240, w)
        assertEquals(320, h)
        val (minW, maxH) = CustomSizeMath.resolvePx(5f, 9999f, SizeUnit.PX)
        assertEquals(40, minW)
        assertEquals(4000, maxH)
    }
}
