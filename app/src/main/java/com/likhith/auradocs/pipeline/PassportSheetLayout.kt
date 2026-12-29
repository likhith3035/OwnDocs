package com.likhith.auradocs.pipeline

/**
 * Pure-Kotlin passport photo standards, background presets, and exact-millimeter sheet layout math.
 * Zero Android dependencies so every grid calculation is verified by local JVM unit tests.
 */
enum class PassportPhotoSize(
    val label: String,
    val subtitle: String,
    val widthMm: Float,
    val heightMm: Float,
    val exportWidthPx: Int,
    val exportHeightPx: Int,
) {
    INDIA_35X45("India 35×45", "Passport · PAN · UPSC", 35f, 45f, 413, 531),
    US_51X51("US 2×2\"", "Visa · OCI · Green Card", 50.8f, 50.8f, 600, 600),
    STAMP_25X30("Stamp 25×30", "College · Forms · ID", 25f, 30f, 295, 354),
}

enum class PassportPaper(
    val label: String,
    val widthMm: Float,
    val heightMm: Float,
) {
    PHOTO_4X6("4×6\" Photo", 101.6f, 152.4f),
    A4("A4 Sheet", 210f, 297f),
}

enum class PassportBgPreset(
    val label: String,
    val colorArgb: Int?,
) {
    ORIGINAL("Original", null),
    WHITE("White", 0xFFFFFFFF.toInt()),
    OFF_WHITE("Off-White", 0xFFF1F5F9.toInt()),
    SKY_BLUE("Sky Blue", 0xFFCFE4FA.toInt()),
    STUDIO_BLUE("Studio Blue", 0xFF2B6CB0.toInt()),
    ROYAL_BLUE("Royal Blue", 0xFF1D4ED8.toInt()),
    CREAM("Cream", 0xFFFAF7F0.toInt()),
}

data class SheetSlotMm(
    val xMm: Float,
    val yMm: Float,
    val widthMm: Float,
    val heightMm: Float,
)

data class PassportSheetPlan(
    val paperWidthMm: Float,
    val paperHeightMm: Float,
    val photoWidthMm: Float,
    val photoHeightMm: Float,
    val cols: Int,
    val rows: Int,
    val slots: List<SheetSlotMm>,
)

object PassportSheetLayout {
    val ALLOWED_COUNTS = listOf(2, 4, 6, 8)
    const val CUT_GAP_MM = 2.0f
    private const val MIN_MARGIN_MM = 2.0f

    /**
     * Computes exact non-overlapping physical millimeter positions for **2, 4, 6, or 8**
     * passport photos on **4×6" photo paper** or **A4**, automatically picking portrait or
     * landscape orientation so photos fit at **100% real-world physical size** whenever possible.
     */
    fun computePlan(
        count: Int,
        photoSize: PassportPhotoSize,
        paper: PassportPaper,
    ): PassportSheetPlan {
        val safeCount = count.coerceIn(1, 8)
        val candidates = listOf(
            paper.widthMm to paper.heightMm,
            paper.heightMm to paper.widthMm,
        )

        var best: PassportSheetPlan? = null
        var bestAreaWaste = Float.MAX_VALUE

        for ((pw, ph) in candidates) {
            for (cols in 1..safeCount) {
                val rows = (safeCount + cols - 1) / cols
                val totalW = cols * photoSize.widthMm + (cols - 1) * CUT_GAP_MM + MIN_MARGIN_MM * 2f
                val totalH = rows * photoSize.heightMm + (rows - 1) * CUT_GAP_MM + MIN_MARGIN_MM * 2f
                if (totalW <= pw + 0.01f && totalH <= ph + 0.01f) {
                    val usedArea = cols * rows * photoSize.widthMm * photoSize.heightMm
                    val waste = (pw * ph) - usedArea
                    val emptySlots = (cols * rows) - safeCount
                    val score = waste + emptySlots * 5000f
                    if (score < bestAreaWaste) {
                        bestAreaWaste = score
                        best = buildCenteredPlan(pw, ph, photoSize.widthMm, photoSize.heightMm, cols, rows, safeCount)
                    }
                }
            }
        }

        // Fallback if e.g. 8 × US 2×2" exceeds 4×6" slightly: cleanly scale down proportionally to fit
        if (best == null) {
            val cols = if (safeCount <= 2) 2 else if (safeCount <= 4) 2 else 3
            val rows = (safeCount + cols - 1) / cols
            val pw = if (cols > rows) maxOf(paper.widthMm, paper.heightMm) else minOf(paper.widthMm, paper.heightMm)
            val ph = if (cols > rows) minOf(paper.widthMm, paper.heightMm) else maxOf(paper.widthMm, paper.heightMm)
            val availW = pw - MIN_MARGIN_MM * 2f - (cols - 1) * CUT_GAP_MM
            val availH = ph - MIN_MARGIN_MM * 2f - (rows - 1) * CUT_GAP_MM
            val scale = minOf(availW / (cols * photoSize.widthMm), availH / (rows * photoSize.heightMm))
            val scaledW = photoSize.widthMm * scale
            val scaledH = photoSize.heightMm * scale
            best = buildCenteredPlan(pw, ph, scaledW, scaledH, cols, rows, safeCount)
        }

        return best
    }

    private fun buildCenteredPlan(
        paperW: Float,
        paperH: Float,
        photoW: Float,
        photoH: Float,
        cols: Int,
        rows: Int,
        count: Int,
    ): PassportSheetPlan {
        val gridW = cols * photoW + (cols - 1) * CUT_GAP_MM
        val gridH = rows * photoH + (rows - 1) * CUT_GAP_MM
        val startX = (paperW - gridW) / 2f
        val startY = (paperH - gridH) / 2f

        val slots = ArrayList<SheetSlotMm>(count)
        var i = 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (i >= count) break
                slots.add(
                    SheetSlotMm(
                        xMm = startX + c * (photoW + CUT_GAP_MM),
                        yMm = startY + r * (photoH + CUT_GAP_MM),
                        widthMm = photoW,
                        heightMm = photoH,
                    ),
                )
                i++
            }
        }
        return PassportSheetPlan(
            paperWidthMm = paperW,
            paperHeightMm = paperH,
            photoWidthMm = photoW,
            photoHeightMm = photoH,
            cols = cols,
            rows = rows,
            slots = slots,
        )
    }
}
