package com.likhith.auradocs

import com.likhith.auradocs.pipeline.PdfUtilitiesEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class PdfUtilitiesTest {

    @Test
    fun formatSelectionRangeGroupsConsecutivePages() {
        assertEquals("", PdfUtilitiesEngine.formatSelectionRange(emptyList()))
        assertEquals("3", PdfUtilitiesEngine.formatSelectionRange(listOf(3)))
        assertEquals("1-3, 5, 7-8", PdfUtilitiesEngine.formatSelectionRange(listOf(8, 1, 3, 2, 5, 7, 5)))
        assertEquals("2, 4, 6", PdfUtilitiesEngine.formatSelectionRange(listOf(2, 4, 6)))
    }

    @Test
    fun oddEvenAndInvertSelectionWorkCleanly() {
        assertEquals(listOf(1, 3, 5), PdfUtilitiesEngine.selectOddPages(6))
        assertEquals(listOf(2, 4, 6), PdfUtilitiesEngine.selectEvenPages(6))
        assertEquals(listOf(2, 4, 5), PdfUtilitiesEngine.invertSelection(setOf(1, 3, 6), 6))
    }

    @Test
    fun nUpGridMatchesExpectedLayout() {
        assertEquals(1 to 2, PdfUtilitiesEngine.nUpGridFor(2))
        assertEquals(2 to 2, PdfUtilitiesEngine.nUpGridFor(4))
        assertEquals(2 to 3, PdfUtilitiesEngine.nUpGridFor(6))
    }
}
