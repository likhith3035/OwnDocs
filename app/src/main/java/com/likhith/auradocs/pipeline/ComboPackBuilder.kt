package com.likhith.auradocs.pipeline

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import com.likhith.auradocs.data.AuraDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates an **Exam-Portal Auto Combo Pack** `.zip` in one tap containing:
 * - `photo_<WxH>_<KB>KB.jpg` (from the document's active/first page)
 * - `signature_<WxH>_<KB>KB.jpg` (from latest saved signature PNG, white-backed for portal rules)
 * - `document_<KB>KB.pdf` (all pages compressed cleanly to portal KB limit)
 */
object ComboPackBuilder {

    suspend fun buildComboZip(
        doc: AuraDocument,
        pack: ExamComboPack,
        signatureFile: File?,
        outZip: File,
        tempDir: File,
    ): File = withContext(Dispatchers.IO) {
        tempDir.mkdirs()
        val tempPdf = File(tempDir, "combo_doc_${System.currentTimeMillis()}.pdf")
        try {
            PdfEngine.exportPagesToPdf(doc.pages, tempPdf, targetMaxKb = pack.pdfMaxKb)

            val firstPage = doc.pages.firstOrNull()
            val photoBytes = firstPage?.let { page ->
                val bmp = BitmapFactory.decodeFile(page.processedPath) ?: return@let null
                val res = ExactKbCompressor.compressToTargetKb(
                    source = bmp,
                    targetMaxKb = pack.photoMaxKb,
                    exactWidthPx = pack.photoW,
                    exactHeightPx = pack.photoH,
                )
                bmp.recycle()
                res.bytes
            }

            val signBytes = signatureFile?.takeIf { it.exists() }?.let { sig ->
                val raw = BitmapFactory.decodeFile(sig.absolutePath) ?: return@let null
                // Composite transparent signature PNG over pure white before JPEG encoding
                val whiteBg = Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888)
                Canvas(whiteBg).apply {
                    drawColor(Color.WHITE)
                    drawBitmap(raw, 0f, 0f, null)
                }
                raw.recycle()
                val res = ExactKbCompressor.compressToTargetKb(
                    source = whiteBg,
                    targetMaxKb = pack.signMaxKb,
                    exactWidthPx = pack.signW,
                    exactHeightPx = pack.signH,
                )
                whiteBg.recycle()
                res.bytes
            }

            ZipOutputStream(FileOutputStream(outZip)).use { zos ->
                if (photoBytes != null) {
                    zos.putNextEntry(ZipEntry("photo_${pack.photoW}x${pack.photoH}_${pack.photoMaxKb}KB.jpg"))
                    zos.write(photoBytes)
                    zos.closeEntry()
                }
                if (signBytes != null) {
                    zos.putNextEntry(ZipEntry("signature_${pack.signW}x${pack.signH}_${pack.signMaxKb}KB.jpg"))
                    zos.write(signBytes)
                    zos.closeEntry()
                }
                if (tempPdf.exists()) {
                    zos.putNextEntry(ZipEntry("document_${pack.pdfMaxKb}KB.pdf"))
                    tempPdf.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        } finally {
            runCatching { tempPdf.delete() }
        }
        outZip
    }
}
