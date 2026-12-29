package com.likhith.auradocs.engine

import android.net.Uri
import com.likhith.auradocs.data.DocMode

/**
 * Strategy Pattern abstraction unifying AuraDocs' hybrid capture engines:
 * 1. [MlKitScannerEngine] (primary Google neural glare/fold/finger removal)
 * 2. Gallery / Camera fallback processed through [FallbackQuadDetector] + 3x loupe
 *
 * Both engines feed straight into the single offline Certificate / ID / Exact-KB / PDF studio.
 */
interface DocumentScannerEngine {
    val id: String
    val displayName: String

    data class ScanOutcome(
        val pageUris: List<Uri>,
        val engineId: String,
        val preCropped: Boolean,
        val errorMessage: String? = null,
    )

    fun suggestedPageLimit(mode: DocMode): Int = when (mode) {
        DocMode.CERTIFICATE -> 1
        DocMode.ID_CARD -> 2
        DocMode.MULTI_PAGE -> 50
        DocMode.PORTAL_MEDIA -> 1
    }
}
