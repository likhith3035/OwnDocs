package com.likhith.auradocs

import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.data.ImageAdjustments
import com.likhith.auradocs.data.ScanPage
import com.likhith.auradocs.data.TextStamp
import com.likhith.auradocs.pipeline.PortalPresets
import com.likhith.auradocs.security.VaultBackupManager
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlagshipBatchTest {

    @Test
    fun vaultBackup_encryptAndDecryptRoundTrip() {
        val sample = "AuraDocs encrypted backup payload!".toByteArray(Charsets.UTF_8)
        val enc = VaultBackupManager.encryptBytes(sample, "pass3035")
        val dec = VaultBackupManager.decryptBytes(enc, "pass3035")
        assertArrayEquals(sample, dec)
    }

    @Test(expected = Exception::class)
    fun vaultBackup_wrongPasswordFailsDecryption() {
        val sample = "secret vault data".toByteArray(Charsets.UTF_8)
        val enc = VaultBackupManager.encryptBytes(sample, "correctPass")
        VaultBackupManager.decryptBytes(enc, "wrongPass")
    }

    @Test
    fun textStampAndAdjustments_clampAndRoundTripJson() {
        val stamp = TextStamp(
            id = "t1",
            text = "Self-Attested",
            centerXFrac = 1.5f,
            centerYFrac = -0.2f,
            sizeFrac = 0.25f,
        ).clamped()
        assertEquals(0.94f, stamp.centerXFrac, 0.0001f)
        assertEquals(0.06f, stamp.centerYFrac, 0.0001f)
        assertEquals(0.09f, stamp.sizeFrac, 0.0001f)

        val neutral = ImageAdjustments()
        assertTrue(neutral.isNeutral())
        val tuned = ImageAdjustments(brightness = 99f, contrast = 3.0f, shadowLift = 0.6f).clamped()
        assertFalse(tuned.isNeutral())
        assertEquals(60f, tuned.brightness, 0.001f)
        assertEquals(1.8f, tuned.contrast, 0.001f)

        val page = ScanPage(
            id = "p9",
            originalPath = "/a.jpg",
            processedPath = "/b.jpg",
            textStamps = listOf(stamp),
            adjustments = tuned,
        )
        val decoded = Json.decodeFromString<ScanPage>(Json.encodeToString(page))
        assertEquals(1, decoded.textStamps.size)
        assertEquals("Self-Attested", decoded.textStamps.first().text)
        assertEquals(0.6f, decoded.adjustments.shadowLift, 0.001f)
    }

    @Test
    fun documentExpiryAndComboPacks_areValid() {
        val now = 1_700_000_000_000L
        val docNoExp = AuraDocument("d1", "Cert", DocMode.CERTIFICATE, emptyList(), now, now)
        assertNull(docNoExp.daysUntilExpiry(now))

        val docFuture = docNoExp.copy(expiryDateMs = now + 45L * 86_400_000L)
        assertEquals(45, docFuture.daysUntilExpiry(now))

        val docExpired = docNoExp.copy(expiryDateMs = now - 2L * 86_400_000L)
        assertTrue((docExpired.daysUntilExpiry(now) ?: 0) < 0)

        assertTrue(PortalPresets.EXAM_COMBO_PACKS.size >= 4)
        PortalPresets.EXAM_COMBO_PACKS.forEach { pack ->
            assertNotNull(pack.id)
            assertTrue(pack.photoMaxKb > 0 && pack.signMaxKb > 0 && pack.pdfMaxKb > 0)
        }
    }
}
