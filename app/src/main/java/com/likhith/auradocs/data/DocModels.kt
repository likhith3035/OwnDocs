package com.likhith.auradocs.data

import kotlinx.serialization.Serializable

/** Supported capture & document studio modes tailored for students, jobs, and everyday paperwork. */
@Serializable
enum class DocMode(val label: String, val shortLabel: String) {
    CERTIFICATE("Certificate / Doc", "Doc"),
    ID_CARD("2-Side ID Card", "ID Card"),
    MULTI_PAGE("Multi-Page Packet", "Multi"),
    PORTAL_MEDIA("Photo / Signature", "Portal"),
}

/** Non-destructive enhancement filters (original photo is always kept until user deletes it). */
@Serializable
enum class FilterPreset(val label: String) {
    MAGIC_PRO("Magic Pro"),
    CERTIFICATE_COLOR("Certificate"),
    CRISP_TEXT("Crisp Text"),
    CLEAN_BW("Clean B&W"),
    ORIGINAL("Original"),
}

/** Normalized [0f..1f] corner point used for safe non-destructive cropping & 3x loupe editing. */
@Serializable
data class NormPoint(val x: Float, val y: Float) {
    fun clamped(): NormPoint = NormPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
}

/** Ordered quad: top-left, top-right, bottom-right, bottom-left. */
@Serializable
data class CropQuad(
    val topLeft: NormPoint = NormPoint(0.02f, 0.02f),
    val topRight: NormPoint = NormPoint(0.98f, 0.02f),
    val bottomRight: NormPoint = NormPoint(0.98f, 0.98f),
    val bottomLeft: NormPoint = NormPoint(0.02f, 0.98f),
) {
    fun isFullFrame(): Boolean =
        topLeft.x <= 0.025f && topLeft.y <= 0.025f &&
            topRight.x >= 0.975f && topRight.y <= 0.025f &&
            bottomRight.x >= 0.975f && bottomRight.y >= 0.975f &&
            bottomLeft.x <= 0.025f && bottomLeft.y >= 0.975f

    companion object {
        val FULL_SAFE = CropQuad(
            topLeft = NormPoint(0f, 0f),
            topRight = NormPoint(1f, 0f),
            bottomRight = NormPoint(1f, 1f),
            bottomLeft = NormPoint(0f, 1f),
        )
    }
}

/** Non-destructive signature / date stamp overlay anchored in normalized page coordinates. */
@Serializable
data class SignatureStamp(
    val id: String,
    val signaturePath: String,
    val centerXFrac: Float = 0.72f,
    val centerYFrac: Float = 0.84f,
    val widthFrac: Float = 0.30f,
    val rotationDeg: Float = 0f,
    val dateLabel: String? = null,
) {
    fun clamped(): SignatureStamp = copy(
        centerXFrac = centerXFrac.coerceIn(0.08f, 0.92f),
        centerYFrac = centerYFrac.coerceIn(0.08f, 0.92f),
        widthFrac = widthFrac.coerceIn(0.12f, 0.75f),
        rotationDeg = rotationDeg.coerceIn(-45f, 45f),
    )
}

/** Non-destructive form-fill text stamp (Name, Roll No., Self-Attested, Date, Place). */
@Serializable
data class TextStamp(
    val id: String,
    val text: String,
    val centerXFrac: Float = 0.50f,
    val centerYFrac: Float = 0.50f,
    /** Text size expressed as fraction of page width (0.018..0.09). */
    val sizeFrac: Float = 0.036f,
    val isBold: Boolean = true,
    val colorHex: Long = 0xFF0A2472,
) {
    fun clamped(): TextStamp = copy(
        centerXFrac = centerXFrac.coerceIn(0.06f, 0.94f),
        centerYFrac = centerYFrac.coerceIn(0.06f, 0.94f),
        sizeFrac = sizeFrac.coerceIn(0.018f, 0.09f),
    )
}

/** Manual non-destructive tonal sliders for hostel/tube-light shadows & uneven exposure. */
@Serializable
data class ImageAdjustments(
    /** Range: -60f..+60f (0f = neutral). */
    val brightness: Float = 0f,
    /** Range: 0.6f..1.8f (1f = neutral). */
    val contrast: Float = 1f,
    /** Range: 0f..1f (0f = off, lifts dark shadows evenly). */
    val shadowLift: Float = 0f,
) {
    fun isNeutral(): Boolean =
        kotlin.math.abs(brightness) < 0.5f &&
            kotlin.math.abs(contrast - 1f) < 0.01f &&
            shadowLift < 0.01f

    fun clamped(): ImageAdjustments = copy(
        brightness = brightness.coerceIn(-60f, 60f),
        contrast = contrast.coerceIn(0.6f, 1.8f),
        shadowLift = shadowLift.coerceIn(0f, 1f),
    )
}

/** Non-destructive watermark config (burned crisply into previews & exports). */
@Serializable
data class WatermarkConfig(
    val text: String = "",
    val opacity: Float = 0.24f,
    val includeDate: Boolean = true,
)

/** Permanent blackout box in normalized [0..1] page coordinates (burns solid black pixels on export). */
@Serializable
data class RedactBox(
    val id: String,
    val leftFrac: Float,
    val topFrac: Float,
    val rightFrac: Float,
    val bottomFrac: Float,
) {
    fun normalized(): RedactBox {
        val l = leftFrac.coerceIn(0f, 1f)
        val r = rightFrac.coerceIn(0f, 1f)
        val t = topFrac.coerceIn(0f, 1f)
        val b = bottomFrac.coerceIn(0f, 1f)
        return copy(
            leftFrac = minOf(l, r),
            rightFrac = maxOf(l, r),
            topFrac = minOf(t, b),
            bottomFrac = maxOf(t, b),
        )
    }
}

@Serializable
data class ScanPage(
    val id: String,
    /** Uncropped original image path inside app-private storage (guarantees zero data loss). */
    val originalPath: String,
    /** Latest rendered/processed image preview path inside app-private storage. */
    val processedPath: String,
    val quad: CropQuad = CropQuad.FULL_SAFE,
    val filter: FilterPreset = FilterPreset.CERTIFICATE_COLOR,
    val rotationDeg: Int = 0,
    val label: String = "",
    val blurWarning: Boolean = false,
    val stamps: List<SignatureStamp> = emptyList(),
    val textStamps: List<TextStamp> = emptyList(),
    val adjustments: ImageAdjustments = ImageAdjustments(),
    val redactions: List<RedactBox> = emptyList(),
    /** Optional anti-misuse diagonal tiled watermark. */
    val watermark: WatermarkConfig? = null,
    /** Optional non-destructive transparent PNG overlay for Highlighter / Pen / Whiteout Retouch. */
    val markupOverlayPath: String? = null,
    val ocrText: String = "",
)

@Serializable
data class AuraDocument(
    val id: String,
    val title: String,
    val mode: DocMode,
    val pages: List<ScanPage>,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val lastExportedSizeBytes: Long? = null,
    val folder: String = "",
    val locked: Boolean = false,
    /** Pins frequently used documents (Aadhaar, Resume, College ID) to the top of the Vault. */
    val pinned: Boolean = false,
    /** Optional epoch millis for Passport / DL / Insurance / ID expiry reminder. */
    val expiryDateMs: Long? = null,
) {
    fun matchesQuery(query: String): Boolean {
        if (query.isBlank()) return true
        val q = query.trim()
        return title.contains(q, ignoreCase = true) ||
            folder.contains(q, ignoreCase = true) ||
            pages.any { it.ocrText.contains(q, ignoreCase = true) }
    }

    /** Returns remaining whole days until expiry (negative if already expired), or null if unset. */
    fun daysUntilExpiry(nowMs: Long = System.currentTimeMillis()): Int? {
        val exp = expiryDateMs ?: return null
        val diff = exp - nowMs
        return kotlin.math.floor(diff / 86_400_000.0).toInt()
    }
}

object SmartFolders {
    val PRESETS = listOf("BTech Certs", "IDs", "Semester Notes", "Receipts", "Resumes")
}

data class ExportResult(
    val fileName: String,
    val path: String,
    val mimeType: String,
    val sizeBytes: Long,
    val qualityUsed: Int? = null,
    val dimensions: String? = null,
)
