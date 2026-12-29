package com.likhith.auradocs.pipeline

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class OcrScript(val label: String) {
    ENGLISH("English"),
    HINDI("Hindi"),
}

data class OcrBlockInfo(
    val text: String,
    val leftFrac: Float,
    val topFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
)

data class OcrResult(
    val fullText: String,
    val script: OcrScript,
    val blocks: List<OcrBlockInfo> = emptyList(),
)

/**
 * 100% on-device offline OCR engine using Google ML Kit thin Play Services models.
 * Adds near-zero APK size and requires ZERO INTERNET permission in AuraDocs' manifest.
 */
object OcrEngine {

    suspend fun recognizeBitmap(
        bitmap: Bitmap,
        script: OcrScript = OcrScript.ENGLISH,
    ): OcrResult = withContext(Dispatchers.Default) {
        val recognizer = when (script) {
            OcrScript.ENGLISH -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            OcrScript.HINDI -> TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
        }
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(image).await()
            val bw = bitmap.width.coerceAtLeast(1).toFloat()
            val bh = bitmap.height.coerceAtLeast(1).toFloat()
            val blocks = result.textBlocks.mapNotNull { block ->
                val box = block.boundingBox ?: return@mapNotNull null
                OcrBlockInfo(
                    text = block.text.trim(),
                    leftFrac = (box.left / bw).coerceIn(0f, 1f),
                    topFrac = (box.top / bh).coerceIn(0f, 1f),
                    widthFrac = (box.width() / bw).coerceIn(0f, 1f),
                    heightFrac = (box.height() / bh).coerceIn(0f, 1f),
                )
            }
            OcrResult(
                fullText = result.text.trim(),
                script = script,
                blocks = blocks,
            )
        } finally {
            runCatching { recognizer.close() }
        }
    }
}
