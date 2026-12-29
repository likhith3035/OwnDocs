package com.likhith.auradocs.engine

import android.app.Activity
import android.content.IntentSender
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.likhith.auradocs.data.DocMode

/**
 * Primary engine in AuraDocs' hybrid architecture.
 * Uses Google's on-device neural ML Kit Document Scanner (handles glossy laminated BTech
 * certificates, fingers, folds, and white-on-white paper with near-zero APK size bloat).
 * Falls back cleanly to gallery/camera + [FallbackQuadDetector] when Play Services is unavailable.
 */
object MlKitScannerEngine : DocumentScannerEngine {
    override val id: String = "mlkit"
    override val displayName: String = "AI Smart Scan"

    fun buildStartIntent(
        activity: Activity,
        mode: DocMode,
        onReady: (IntentSender) -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        val pageLimit = suggestedPageLimit(mode)
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(pageLimit)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(activity)
            .addOnSuccessListener { sender -> onReady(sender) }
            .addOnFailureListener { err ->
                onUnavailable(err.message ?: "Smart Scanner unavailable — using offline fallback.")
            }
    }
}
