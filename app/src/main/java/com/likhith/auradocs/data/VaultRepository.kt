package com.likhith.auradocs.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.likhith.auradocs.engine.FallbackQuadDetector
import com.likhith.auradocs.pipeline.ImageFilters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Local-only app-private vault storing non-destructive original snaps, processed renders,
 * and atomic JSON metadata. Zero cloud, zero external storage permission needed.
 */
class VaultRepository(private val context: Context) {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val vaultDir: File = File(context.filesDir, "vault").apply { mkdirs() }
    private val saveMutex = Mutex()
    private val pagesDir: File = File(vaultDir, "pages").apply { mkdirs() }
    private val signaturesDir: File = File(vaultDir, "signatures").apply { mkdirs() }
    private val exportsDir: File = File(context.cacheDir, "exports").apply { mkdirs() }
    private val indexFile: File = File(vaultDir, "documents.json")

    suspend fun loadDocuments(): List<AuraDocument> = withContext(Dispatchers.IO) {
        runCatching {
            if (!indexFile.exists()) return@withContext emptyList()
            json.decodeFromString<List<AuraDocument>>(indexFile.readText())
                .sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }

    suspend fun saveDocuments(docs: List<AuraDocument>) = withContext(Dispatchers.IO) {
        saveMutex.withLock {
            vaultDir.mkdirs()
            val encoded = json.encodeToString(docs)
            val tmp = File(vaultDir, "documents_${System.nanoTime()}.tmp")
            try {
                tmp.writeText(encoded)
                if (!tmp.renameTo(indexFile)) {
                    indexFile.writeText(encoded)
                }
            } finally {
                if (tmp.exists()) runCatching { tmp.delete() }
            }
        }
    }

    /** Copies an imported/scanned URI safely into app-private non-destructive storage and renders initial preview. */
    suspend fun ingestPageFromUri(
        uri: Uri,
        filter: FilterPreset = FilterPreset.CERTIFICATE_COLOR,
        label: String = "",
        alreadyCroppedByMlKit: Boolean = false,
    ): ScanPage = withContext(Dispatchers.IO) {
        val pageId = UUID.randomUUID().toString()
        val origFile = File(pagesDir, "${pageId}_orig.jpg")
        val procFile = File(pagesDir, "${pageId}_proc.jpg")

        val bitmap = ImageFilters.decodeUprightBitmap(context, uri, maxDimension = 2200)
            ?: error("Could not decode image")

        FileOutputStream(origFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
        }

        val detected = if (alreadyCroppedByMlKit) {
            CropQuad.FULL_SAFE
        } else {
            FallbackQuadDetector.detectSafeQuad(bitmap, safeMarginFraction = 0.02f)
        }
        val isBlurry = FallbackQuadDetector.isLikelyBlurry(bitmap)

        val rendered = ImageFilters.applyPipeline(
            source = bitmap,
            quad = detected,
            filter = filter,
            rotationDeg = 0,
        )
        FileOutputStream(procFile).use { out ->
            rendered.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        if (rendered !== bitmap) rendered.recycle()
        bitmap.recycle()

        ScanPage(
            id = pageId,
            originalPath = origFile.absolutePath,
            processedPath = procFile.absolutePath,
            quad = detected,
            filter = filter,
            rotationDeg = 0,
            label = label,
            blurWarning = isBlurry,
        )
    }

    suspend fun rerenderPage(
        page: ScanPage,
        newQuad: CropQuad = page.quad,
        newFilter: FilterPreset = page.filter,
        newRotationDeg: Int = page.rotationDeg,
        newAdjustments: ImageAdjustments = page.adjustments,
        newStamps: List<SignatureStamp> = page.stamps,
        newTextStamps: List<TextStamp> = page.textStamps,
        newRedactions: List<RedactBox> = page.redactions,
        newWatermark: WatermarkConfig? = page.watermark,
        newMarkupOverlayPath: String? = page.markupOverlayPath,
    ): ScanPage = withContext(Dispatchers.IO) {
        val orig = File(page.originalPath)
        val src = ImageFilters.decodeUprightBitmap(context, Uri.fromFile(orig), maxDimension = 2200)
            ?: return@withContext page
        val base = ImageFilters.applyPipeline(src, newQuad, newFilter, newRotationDeg)
        val tuned = ImageFilters.applyAdjustments(base, newAdjustments)
        val marked = ImageFilters.compositeMarkupOverlay(tuned, newMarkupOverlayPath)
        val redacted = ImageFilters.applyRedactions(marked, newRedactions)
        val signed = ImageFilters.compositeStamps(redacted, newStamps)
        val texted = ImageFilters.compositeTextStamps(signed, newTextStamps)
        val rendered = ImageFilters.applyWatermark(texted, newWatermark)
        val prevProc = File(page.processedPath)
        val outFile = File(pagesDir, "${page.id}_proc_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { out ->
            rendered.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        if (prevProc.absolutePath != outFile.absolutePath && prevProc.absolutePath != page.originalPath) {
            runCatching { prevProc.delete() }
        }
        if (rendered !== texted) rendered.recycle()
        if (texted !== signed) texted.recycle()
        if (signed !== redacted) signed.recycle()
        if (redacted !== marked) redacted.recycle()
        if (marked !== tuned) marked.recycle()
        if (tuned !== base) tuned.recycle()
        if (base !== src) base.recycle()
        src.recycle()
        page.copy(
            processedPath = outFile.absolutePath,
            quad = newQuad,
            filter = newFilter,
            rotationDeg = ((newRotationDeg % 360) + 360) % 360,
            adjustments = newAdjustments.clamped(),
            stamps = newStamps,
            textStamps = newTextStamps,
            redactions = newRedactions,
            watermark = newWatermark,
            markupOverlayPath = newMarkupOverlayPath,
        )
    }

    suspend fun saveMarkupOverlay(pageId: String, bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val outFile = File(pagesDir, "${pageId}_markup.png")
        FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        outFile.absolutePath
    }

    /**
     * **2-Page Book Spread Auto-Split**: splits a wide/landscape page down the center spine
     * into two crisp independent pages (Left Page + Right Page).
     */
    suspend fun splitBookSpread(page: ScanPage): Pair<ScanPage, ScanPage> = withContext(Dispatchers.IO) {
        val src = android.graphics.BitmapFactory.decodeFile(page.processedPath)
            ?: android.graphics.BitmapFactory.decodeFile(page.originalPath)
            ?: error("Could not decode page")
        val halfW = (src.width / 2).coerceAtLeast(100)
        val leftBmp = Bitmap.createBitmap(src, 0, 0, halfW, src.height)
        val rightBmp = Bitmap.createBitmap(src, halfW, 0, src.width - halfW, src.height)
        src.recycle()

        fun persistHalf(bmp: Bitmap, suffix: String): ScanPage {
            val newId = UUID.randomUUID().toString()
            val origF = File(pagesDir, "${newId}_orig.jpg")
            val procF = File(pagesDir, "${newId}_proc.jpg")
            FileOutputStream(origF).use { bmp.compress(Bitmap.CompressFormat.JPEG, 94, it) }
            FileOutputStream(procF).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            bmp.recycle()
            return ScanPage(
                id = newId,
                originalPath = origF.absolutePath,
                processedPath = procF.absolutePath,
                filter = FilterPreset.ORIGINAL,
                label = suffix,
            )
        }
        val leftPage = persistHalf(leftBmp, "${page.label} (L)".trim())
        val rightPage = persistHalf(rightBmp, "${page.label} (R)".trim())
        leftPage to rightPage
    }

    /** Creates an independent deep copy of a page (so duplicating/copying across docs never breaks files on delete). */
    suspend fun clonePageFiles(source: ScanPage, newLabel: String = source.label): ScanPage = withContext(Dispatchers.IO) {
        val newId = UUID.randomUUID().toString()
        val origDst = File(pagesDir, "${newId}_orig.jpg")
        val procDst = File(pagesDir, "${newId}_proc.jpg")
        val origSrc = File(source.originalPath)
        val procSrc = File(source.processedPath)
        if (origSrc.exists()) origSrc.copyTo(origDst, overwrite = true)
        if (procSrc.exists()) procSrc.copyTo(procDst, overwrite = true)
        source.copy(
            id = newId,
            originalPath = origDst.absolutePath,
            processedPath = procDst.absolutePath,
            label = newLabel,
        )
    }

    fun deleteDocumentFiles(doc: AuraDocument) {
        doc.pages.forEach { p ->
            runCatching { File(p.originalPath).delete() }
            runCatching { File(p.processedPath).delete() }
        }
    }

    fun createExportFile(fileName: String): File {
        val safe = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "owndocs_export.pdf" }
        return File(exportsDir, safe)
    }

    suspend fun saveSignatureBitmap(bitmap: Bitmap, name: String): File = withContext(Dispatchers.IO) {
        val safe = name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "signature" }
        val file = File(signaturesDir, "${safe}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        file
    }

    fun listSignatures(): List<File> =
        signaturesDir.listFiles()?.filter { it.extension.equals("png", true) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()

    fun getVaultSizeBytes(): Long =
        vaultDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun getExportCacheSizeBytes(): Long =
        exportsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clearExportCache(): Long {
        val before = getExportCacheSizeBytes()
        exportsDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
        return before
    }

    /** Saves an export cleanly to Downloads/AuraDocs (or Pictures/AuraDocs for images) via Scoped Storage MediaStore. */
    suspend fun saveToPublicStorage(file: File, mimeType: String): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val isImage = mimeType.startsWith("image/")
            val collection = if (isImage) {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Files.getContentUri("external")
            }
            val relPath = if (isImage) {
                "${Environment.DIRECTORY_PICTURES}/OwnDocs"
            } else {
                "${Environment.DIRECTORY_DOWNLOADS}/OwnDocs"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(collection, values) ?: return@withContext null
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String = "Share via OwnDocs") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    companion object {
        fun formatBytes(bytes: Long): String = when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024f)
            else -> String.format(java.util.Locale.US, "%.2f MB", bytes / (1024f * 1024f))
        }
    }
}
