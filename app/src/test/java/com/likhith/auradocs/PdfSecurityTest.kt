package com.likhith.auradocs

import com.likhith.auradocs.pipeline.PdfEngine
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File

class PdfSecurityTest {

    @Test
    fun lockAndUnlock_roundTripsAes256PasswordProtection() {
        val rawBytes = ByteArrayOutputStream().use { out ->
            PDDocument().use { doc ->
                doc.addPage(PDPage())
                doc.save(out)
            }
            out.toByteArray()
        }

        val lockedFile = File.createTempFile("aura_locked_", ".pdf")
        val unlockedFile = File.createTempFile("aura_unlocked_", ".pdf")
        try {
            PdfEngine.lockPdfStream(rawBytes.inputStream(), "secret123", printOnly = true, outFile = lockedFile)
            assertTrue(lockedFile.length() > 0)

            // Wrong password must fail
            var wrongRejected = false
            try {
                PDDocument.load(lockedFile, "wrongpass").close()
            } catch (_: Exception) {
                wrongRejected = true
            }
            assertTrue("Wrong password should fail", wrongRejected)

            // Right password opens & unlocks cleanly
            PDDocument.load(lockedFile, "secret123").use { doc ->
                assertTrue(doc.isEncrypted)
                assertFalse(doc.currentAccessPermission.canModify())
            }

            PdfEngine.unlockPdfStream(lockedFile.inputStream(), "secret123", unlockedFile)
            PDDocument.load(unlockedFile).use { doc ->
                assertFalse(doc.isEncrypted)
                assertTrue(doc.numberOfPages == 1)
            }
        } catch (e: Exception) {
            fail("PDF lock/unlock failed: ${e.message}")
        } finally {
            lockedFile.delete()
            unlockedFile.delete()
        }
    }
}
