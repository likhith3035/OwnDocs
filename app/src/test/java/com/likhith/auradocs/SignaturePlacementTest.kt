package com.likhith.auradocs

import com.likhith.auradocs.data.SignatureStamp
import org.junit.Assert.assertEquals
import org.junit.Test

class SignaturePlacementTest {

    @Test
    fun clamped_keepsStampSafelyInsidePageBounds() {
        val out = SignatureStamp(
            id = "s1",
            signaturePath = "/tmp/sig.png",
            centerXFrac = 1.5f,
            centerYFrac = -0.3f,
            widthFrac = 2.0f,
            rotationDeg = 90f,
        ).clamped()
        assertEquals(0.92f, out.centerXFrac, 0.001f)
        assertEquals(0.08f, out.centerYFrac, 0.001f)
        assertEquals(0.75f, out.widthFrac, 0.001f)
        assertEquals(45f, out.rotationDeg, 0.001f)
    }
}
