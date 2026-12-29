package com.likhith.auradocs

import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.util.WhatsAppHelper
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppHelperTest {

    @Test
    fun normalizePhone_handlesIndiaDefaultAndInternationalNumbers() {
        assertEquals("919876543210", WhatsAppHelper.normalizePhone("98765 43210", "91"))
        assertEquals("919876543210", WhatsAppHelper.normalizePhone("09876543210", "91"))
        assertEquals("919876543210", WhatsAppHelper.normalizePhone("+91 98765-43210", "91"))
        assertEquals("14155552671", WhatsAppHelper.normalizePhone("+1 415 555 2671", "91"))
        assertNull(WhatsAppHelper.normalizePhone("12345", "91"))
        assertNull(WhatsAppHelper.normalizePhone("", "91"))
    }

    @Test
    fun formatPhoneDisplay_formatsIndianAndInternationalCleanly() {
        assertEquals("+91 98765 43210", WhatsAppHelper.formatPhoneDisplay("919876543210"))
        assertEquals("+14155552671", WhatsAppHelper.formatPhoneDisplay("14155552671"))
    }

    @Test
    fun auraDocument_pinnedFlagPersistsAndSortsFirst() {
        val older = AuraDocument("a", "Aadhaar", DocMode.ID_CARD, emptyList(), 100L, 100L, pinned = true)
        val newer = AuraDocument("b", "Receipt", DocMode.CERTIFICATE, emptyList(), 900L, 900L, pinned = false)
        val sorted = listOf(newer, older)
            .sortedWith(compareByDescending<AuraDocument> { it.pinned }.thenByDescending { it.updatedAtMs })
        assertEquals("a", sorted.first().id)

        val decoded = Json.decodeFromString<AuraDocument>(Json.encodeToString(older))
        assertTrue(decoded.pinned)
    }
}
