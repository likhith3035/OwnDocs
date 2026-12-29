package com.likhith.auradocs.pipeline

/**
 * Exact-KB and exact-pixel presets for real Indian & global exam, job, and govt portals.
 * Saves students from trial-and-error resizing when uploading marksheets, photos, and signatures.
 */
data class PortalPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetMaxKb: Int,
    val targetWidthPx: Int? = null,
    val targetHeightPx: Int? = null,
    val isPdf: Boolean = false,
)

object PortalPresets {
    /** Real physical ISO/IEC 7810 ID-1 card size (Aadhaar / PAN / DL / Student ID) in millimeters. */
    const val ID_CARD_WIDTH_MM = 85.6f
    const val ID_CARD_HEIGHT_MM = 54.0f
    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842
    private const val MM_TO_PT = 72f / 25.4f

    fun idCardWidthPt(): Float = ID_CARD_WIDTH_MM * MM_TO_PT
    fun idCardHeightPt(): Float = ID_CARD_HEIGHT_MM * MM_TO_PT

    val QUICK_KB_TARGETS = listOf(20, 50, 100, 200, 300, 500)

    val ALL_PRESETS = listOf(
        PortalPreset(
            id = "pdf_200kb",
            title = "Certificate PDF · 200 KB",
            subtitle = "Marksheets, degree, internship certs",
            targetMaxKb = 200,
            isPdf = true,
        ),
        PortalPreset(
            id = "pdf_100kb",
            title = "Strict Portal PDF · 100 KB",
            subtitle = "Scholarships, APPSC/TSPSC, job portals",
            targetMaxKb = 100,
            isPdf = true,
        ),
        PortalPreset(
            id = "pdf_500kb",
            title = "HQ Resume / Packet · 500 KB",
            subtitle = "Multi-page placement uploads",
            targetMaxKb = 500,
            isPdf = true,
        ),
        PortalPreset(
            id = "ssc_photo",
            title = "SSC / Govt Photo · 50 KB",
            subtitle = "200 × 230 px passport portrait",
            targetMaxKb = 50,
            targetWidthPx = 200,
            targetHeightPx = 230,
        ),
        PortalPreset(
            id = "ssc_sign",
            title = "Signature · 20 KB",
            subtitle = "140 × 60 px crisp ink on white",
            targetMaxKb = 20,
            targetWidthPx = 140,
            targetHeightPx = 60,
        ),
        PortalPreset(
            id = "upsc_photo",
            title = "UPSC / GATE Photo · 300 KB",
            subtitle = "350 × 350 px square portrait",
            targetMaxKb = 300,
            targetWidthPx = 350,
            targetHeightPx = 350,
        ),
        PortalPreset(
            id = "pan_photo",
            title = "PAN Card Photo · 50 KB",
            subtitle = "213 × 213 px portrait",
            targetMaxKb = 50,
            targetWidthPx = 213,
            targetHeightPx = 213,
        ),
        PortalPreset(
            id = "passport_photo",
            title = "Passport / Visa · 200 KB",
            subtitle = "413 × 531 px (35 × 45 mm)",
            targetMaxKb = 200,
            targetWidthPx = 413,
            targetHeightPx = 531,
        ),
    )

    val EXAM_COMBO_PACKS = listOf(
        ExamComboPack(
            id = "gate_2027",
            title = "GATE 2027 Pack",
            subtitle = "Photo (350×350, ≤300 KB) + Sign (≤80 KB) + ID PDF (≤300 KB)",
            photoW = 350,
            photoH = 350,
            photoMaxKb = 300,
            signW = 280,
            signH = 100,
            signMaxKb = 80,
            pdfMaxKb = 300,
        ),
        ExamComboPack(
            id = "upsc",
            title = "UPSC Pack",
            subtitle = "Photo (350×350, ≤300 KB) + Sign (350×350, ≤300 KB) + ID PDF (≤300 KB)",
            photoW = 350,
            photoH = 350,
            photoMaxKb = 300,
            signW = 350,
            signH = 350,
            signMaxKb = 300,
            pdfMaxKb = 300,
        ),
        ExamComboPack(
            id = "ssc_cgl",
            title = "SSC CGL Pack",
            subtitle = "Photo (200×230, ≤50 KB) + Sign (140×60, ≤20 KB) + ID PDF (≤200 KB)",
            photoW = 200,
            photoH = 230,
            photoMaxKb = 50,
            signW = 140,
            signH = 60,
            signMaxKb = 20,
            pdfMaxKb = 200,
        ),
        ExamComboPack(
            id = "passport_seva",
            title = "Passport Seva Pack",
            subtitle = "Photo (413×531, ≤200 KB) + Sign (140×60, ≤50 KB) + ID PDF (≤500 KB)",
            photoW = 413,
            photoH = 531,
            photoMaxKb = 200,
            signW = 140,
            signH = 60,
            signMaxKb = 50,
            pdfMaxKb = 500,
        ),
    )
}

/** One-tap bundle config that generates Photo + Signature + Document PDF inside one ready-to-upload ZIP. */
data class ExamComboPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val photoW: Int,
    val photoH: Int,
    val photoMaxKb: Int,
    val signW: Int,
    val signH: Int,
    val signMaxKb: Int,
    val pdfMaxKb: Int,
)

enum class SizeUnit(val label: String) {
    PX("px"),
    CM("cm"),
}

object CustomSizeMath {
    /** Converts centimeters to exact pixels at print DPI (default 300 DPI). */
    fun cmToPx(cm: Float, dpi: Int = 300): Int =
        ((cm / 2.54f) * dpi).toInt().coerceIn(40, 4000)

    /** Resolves user-typed Width × Height (`px` or `cm`) into safe exact pixel dimensions. */
    fun resolvePx(width: Float, height: Float, unit: SizeUnit, dpi: Int = 300): Pair<Int, Int> {
        val safeW = width.coerceAtLeast(0.5f)
        val safeH = height.coerceAtLeast(0.5f)
        return when (unit) {
            SizeUnit.PX -> safeW.toInt().coerceIn(40, 4000) to safeH.toInt().coerceIn(40, 4000)
            SizeUnit.CM -> cmToPx(safeW, dpi) to cmToPx(safeH, dpi)
        }
    }
}
