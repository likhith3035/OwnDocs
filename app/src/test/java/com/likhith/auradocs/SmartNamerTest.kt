package com.likhith.auradocs

import com.likhith.auradocs.pipeline.SmartNamer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SmartNamerTest {

    private fun fixedTimeMs(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 29, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun suggestName_detectsProvisionalCertificateAndAadhaar() {
        val now = fixedTimeMs()
        assertEquals(
            "Provisional_Certificate_Dec_2026",
            SmartNamer.suggestName("JNTUA PROVISIONAL CERTIFICATE awarded to student", now),
        )
        assertEquals(
            "Aadhaar_Card_Dec_2026",
            SmartNamer.suggestName("Unique Identification Authority of India - Aadhaar", now),
        )
    }

    @Test
    fun suggestName_detectsPanMarksMemoAndResume() {
        val now = fixedTimeMs()
        assertEquals(
            "PAN_Card_Dec_2026",
            SmartNamer.suggestName("INCOME TAX DEPARTMENT - Permanent Account Number", now),
        )
        assertEquals(
            "Marks_Memo_Dec_2026",
            SmartNamer.suggestName("Semester IV Marks Memo - B.Tech CSE", now),
        )
        assertEquals(
            "Resume_Dec_2026",
            SmartNamer.suggestName("Curriculum Vitae\nSoftware Engineer", now),
        )
    }

    @Test
    fun suggestName_returnsNullForBlankOrUnmatchedText() {
        assertNull(SmartNamer.suggestName("   "))
        assertNull(SmartNamer.suggestName("Random handwritten grocery list"))
        assertTrue(SmartNamer.WATERMARK_PRESETS.isNotEmpty())
    }
}
