package com.likhith.auradocs

import com.likhith.auradocs.data.FilterPreset
import com.likhith.auradocs.pipeline.ExtractedFieldType
import com.likhith.auradocs.pipeline.SmartFieldExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartFieldExtractorTest {

    @Test
    fun extractAll_detectsPhoneEmailPanIfscUpiDateAndUrl() {
        val sample = """
            Name: Kami Likhith
            Phone: +91 98765 43210
            Email: likhith@example.com
            PAN: ABCDE1234F
            IFSC: SBIN0001234
            UPI: likhith@ybl
            Date: 29/12/2026
            Site: https://auradocs.local/info
        """.trimIndent()

        val fields = SmartFieldExtractor.extractAll(sample)
        assertTrue(fields.any { it.type == ExtractedFieldType.PHONE && it.value.contains("98765") })
        assertTrue(fields.any { it.type == ExtractedFieldType.EMAIL && it.value == "likhith@example.com" })
        assertTrue(fields.any { it.type == ExtractedFieldType.PAN && it.value == "ABCDE1234F" })
        assertTrue(fields.any { it.type == ExtractedFieldType.IFSC && it.value == "SBIN0001234" })
        assertTrue(fields.any { it.type == ExtractedFieldType.UPI && it.value == "likhith@ybl" })
        assertTrue(fields.any { it.type == ExtractedFieldType.DATE && it.value == "29/12/2026" })
        assertTrue(fields.any { it.type == ExtractedFieldType.URL && it.value.startsWith("https://") })
        assertEquals(FilterPreset.MAGIC_PRO, FilterPreset.entries.first())
    }

    @Test
    fun extractAll_returnsEmptyForBlankText() {
        assertTrue(SmartFieldExtractor.extractAll("   ").isEmpty())
    }
}
