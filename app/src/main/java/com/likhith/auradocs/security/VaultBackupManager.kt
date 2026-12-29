package com.likhith.auradocs.security

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure-JDK **Encrypted Vault Backup (`.aurabackup`)** engine.
 * Format: `AURABKP1` (8B magic) + 16B random salt + 12B random GCM IV + AES-256-GCM ciphertext(ZIP).
 * Uses PBKDF2-HMAC-SHA256 (100,000 iterations) — zero external dependencies, zero cloud upload.
 */
object VaultBackupManager {
    private val MAGIC = "AURABKP1".toByteArray(Charsets.US_ASCII)
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 100_000

    fun encryptBytes(plainZip: ByteArray, password: String): ByteArray {
        require(password.length >= 4) { "Use a backup password of at least 4 characters." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
        val key = deriveKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        }
        val cipherText = cipher.doFinal(plainZip)

        return ByteArrayOutputStream(MAGIC.size + SALT_LEN + IV_LEN + cipherText.size).apply {
            write(MAGIC)
            write(salt)
            write(iv)
            write(cipherText)
        }.toByteArray()
    }

    fun decryptBytes(payload: ByteArray, password: String): ByteArray {
        require(payload.size > MAGIC.size + SALT_LEN + IV_LEN) { "Invalid backup file." }
        val header = payload.copyOfRange(0, MAGIC.size)
        require(header.contentEquals(MAGIC)) { "Not a valid AuraDocs .aurabackup file." }
        val saltStart = MAGIC.size
        val ivStart = saltStart + SALT_LEN
        val ctStart = ivStart + IV_LEN
        val salt = payload.copyOfRange(saltStart, ivStart)
        val iv = payload.copyOfRange(ivStart, ctStart)
        val cipherText = payload.copyOfRange(ctStart, payload.size)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        }
        return cipher.doFinal(cipherText)
    }

    suspend fun exportEncryptedBackup(
        context: Context,
        password: String,
        outFile: File,
    ): File = withContext(Dispatchers.IO) {
        val vaultDir = File(context.filesDir, "vault")
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            if (vaultDir.exists()) {
                vaultDir.walkTopDown().filter { it.isFile }.forEach { file ->
                    val rel = file.relativeTo(vaultDir).path.replace('\\', '/')
                    zos.putNextEntry(ZipEntry(rel))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
        val encrypted = encryptBytes(baos.toByteArray(), password)
        FileOutputStream(outFile).use { it.write(encrypted) }
        outFile
    }

    suspend fun restoreEncryptedBackup(
        context: Context,
        sourceUri: Uri,
        password: String,
    ): Int = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(sourceUri)?.use(InputStream::readBytes)
            ?: error("Could not read backup file.")
        val zipBytes = decryptBytes(raw, password)
        val vaultDir = File(context.filesDir, "vault").apply { mkdirs() }
        val canonicalRoot = vaultDir.canonicalPath
        var restoredFiles = 0

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val dst = File(vaultDir, entry.name)
                    // Zip-slip protection
                    if (dst.canonicalPath.startsWith(canonicalRoot + File.separator)) {
                        dst.parentFile?.mkdirs()
                        FileOutputStream(dst).use { zis.copyTo(it) }
                        restoredFiles++
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        restoredFiles
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(skf.generateSecret(spec).encoded, "AES")
    }
}
