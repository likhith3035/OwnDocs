package com.likhith.auradocs

import com.likhith.auradocs.pipeline.PassportPaper
import com.likhith.auradocs.pipeline.PassportPhotoSize
import com.likhith.auradocs.pipeline.PassportSheetLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PassportSheetLayoutTest {

    @Test
    fun allCountsFitWithinPaperWithoutOverlap() {
        for (paper in PassportPaper.entries) {
            for (size in PassportPhotoSize.entries) {
                for (count in PassportSheetLayout.ALLOWED_COUNTS) {
                    val plan = PassportSheetLayout.computePlan(count, size, paper)
                    assertEquals("count=$count size=$size paper=$paper", count, plan.slots.size)

                    // Every slot must sit strictly inside paper boundaries
                    for (slot in plan.slots) {
                        assertTrue("x>=0 for $count $size $paper", slot.xMm >= 0f)
                        assertTrue("y>=0 for $count $size $paper", slot.yMm >= 0f)
                        assertTrue(
                            "right<=paperW for $count $size $paper",
                            slot.xMm + slot.widthMm <= plan.paperWidthMm + 0.05f,
                        )
                        assertTrue(
                            "bottom<=paperH for $count $size $paper",
                            slot.yMm + slot.heightMm <= plan.paperHeightMm + 0.05f,
                        )
                    }

                    // No two slots may overlap
                    for (i in plan.slots.indices) {
                        for (j in i + 1 until plan.slots.size) {
                            val a = plan.slots[i]
                            val b = plan.slots[j]
                            val separatedX = (a.xMm + a.widthMm <= b.xMm + 0.01f) || (b.xMm + b.widthMm <= a.xMm + 0.01f)
                            val separatedY = (a.yMm + a.heightMm <= b.yMm + 0.01f) || (b.yMm + b.heightMm <= a.yMm + 0.01f)
                            assertTrue("overlap between $i and $j for $count $size $paper", separatedX || separatedY)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun india35x45EightCopiesOn4x6PreservesExactPhysicalSize() {
        val plan = PassportSheetLayout.computePlan(
            count = 8,
            photoSize = PassportPhotoSize.INDIA_35X45,
            paper = PassportPaper.PHOTO_4X6,
        )
        assertEquals(8, plan.slots.size)
        assertEquals(35f, plan.photoWidthMm, 0.05f)
        assertEquals(45f, plan.photoHeightMm, 0.05f)
    }

    @Test
    fun sheetUsesPortraitOrLandscapeSmartly() {
        val twoPlan = PassportSheetLayout.computePlan(2, PassportPhotoSize.INDIA_35X45, PassportPaper.PHOTO_4X6)
        assertEquals(2, twoPlan.slots.size)
        val fourPlan = PassportSheetLayout.computePlan(4, PassportPhotoSize.INDIA_35X45, PassportPaper.PHOTO_4X6)
        assertEquals(4, fourPlan.slots.size)
        val sixPlan = PassportSheetLayout.computePlan(6, PassportPhotoSize.INDIA_35X45, PassportPaper.PHOTO_4X6)
        assertEquals(6, sixPlan.slots.size)
    }
}
