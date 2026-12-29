package com.likhith.auradocs.docx

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Local atomic JSON repository for editable Word (`.docx`) documents inside AuraDocs' private vault.
 */
class WordRepository(private val context: Context) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val vaultDir: File = File(context.filesDir, "vault").apply { mkdirs() }
    val mediaDir: File = File(vaultDir, "word_media").apply { mkdirs() }
    private val indexFile: File = File(vaultDir, "word_docs.json")

    suspend fun loadWordDocuments(): List<WordDocument> = withContext(Dispatchers.IO) {
        runCatching {
            if (!indexFile.exists()) return@withContext emptyList()
            json.decodeFromString<List<WordDocument>>(indexFile.readText())
                .sortedWith(compareByDescending<WordDocument> { it.pinned }.thenByDescending { it.updatedAtMs })
        }.getOrDefault(emptyList())
    }

    suspend fun saveWordDocuments(docs: List<WordDocument>) = withContext(Dispatchers.IO) {
        val tmp = File(vaultDir, "word_docs.json.tmp")
        tmp.writeText(json.encodeToString(docs))
        if (!tmp.renameTo(indexFile)) {
            indexFile.writeText(tmp.readText())
            tmp.delete()
        }
    }

    suspend fun importMediaFromUri(uri: Uri): File = withContext(Dispatchers.IO) {
        val ext = context.contentResolver.getType(uri)?.let {
            if (it.contains("png")) "png" else "jpg"
        } ?: "jpg"
        val dst = File(mediaDir, "media_${UUID.randomUUID().toString().take(8)}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dst).use { out -> input.copyTo(out) }
        } ?: error("Could not read image")
        dst
    }

    suspend fun copySignatureIntoMedia(signatureFile: File): File = withContext(Dispatchers.IO) {
        val dst = File(mediaDir, "sig_${UUID.randomUUID().toString().take(8)}.png")
        signatureFile.copyTo(dst, overwrite = true)
        dst
    }
}
