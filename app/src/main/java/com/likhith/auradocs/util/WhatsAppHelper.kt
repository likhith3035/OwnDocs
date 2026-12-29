package com.likhith.auradocs.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * 100% offline-friendly **WhatsApp Direct Chat & Document Sender** (zero INTERNET permission needed).
 * Opens WhatsApp / WhatsApp Business straight to an unsaved phone number (e.g. xerox/print shop)
 * and falls back cleanly to system share if WhatsApp isn't installed.
 */
object WhatsAppHelper {
    private const val PREFS = "auradocs_whatsapp_prefs"
    private const val KEY_RECENT = "recent_numbers"
    private const val KEY_COUNTRY = "default_country_code"
    private const val MAX_RECENT = 5

    fun getDefaultCountryCode(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_COUNTRY, "91") ?: "91"

    fun setDefaultCountryCode(context: Context, code: String) {
        val clean = code.filter(Char::isDigit).take(4).ifBlank { "91" }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_COUNTRY, clean).apply()
    }

    fun getRecentNumbers(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_RECENT, "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.length >= 10 }
    }

    fun saveRecentNumber(context: Context, normalizedDigits: String) {
        if (normalizedDigits.length < 10) return
        val next = (listOf(normalizedDigits) + getRecentNumbers(context))
            .distinct()
            .take(MAX_RECENT)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECENT, next.joinToString(",")).apply()
    }

    /**
     * Normalizes user-entered phone numbers to digits-only international format (e.g. `"98765 43210"` -> `"919876543210"`).
     * Returns null if fewer than 10 digits.
     */
    fun normalizePhone(rawInput: String, defaultCountryCode: String = "91"): String? {
        val digits = rawInput.filter(Char::isDigit).trimStart('0')
        if (digits.length < 10) return null
        val cc = defaultCountryCode.filter(Char::isDigit).ifBlank { "91" }
        return if (digits.length == 10) "$cc$digits" else digits
    }

    /** Formats digits cleanly for UI display (e.g. `919876543210` -> `+91 98765 43210`). */
    fun formatPhoneDisplay(digits: String): String {
        val clean = digits.filter(Char::isDigit)
        return when {
            clean.length == 12 && clean.startsWith("91") ->
                "+91 ${clean.substring(2, 7)} ${clean.substring(7)}"
            clean.length > 10 -> "+$clean"
            else -> clean
        }
    }

    /** Opens a WhatsApp chat directly with an unsaved phone number (no contact saving!). */
    fun openDirectChat(
        context: Context,
        rawPhone: String,
        message: String = "",
        defaultCountryCode: String = getDefaultCountryCode(context),
    ): Result<String> {
        val normalized = normalizePhone(rawPhone, defaultCountryCode)
            ?: return Result.failure(IllegalArgumentException("Enter a valid 10+ digit phone number."))
        saveRecentNumber(context, normalized)
        val encodedMsg = if (message.isNotBlank()) "&text=${Uri.encode(message.trim())}" else ""
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$normalized$encodedMsg")

        // Prefer installed WhatsApp directly, then Business, then generic VIEW handler
        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b", null)
        for (pkg in candidates) {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (pkg != null) setPackage(pkg)
            }
            if (tryStart(context, intent)) return Result.success(normalized)
        }
        return Result.failure(ActivityNotFoundException("WhatsApp is not installed on this device."))
    }

    /**
     * Sends a file (PDF / JPG / ZIP) straight to WhatsApp — optionally targeting an unsaved phone number via `jid`.
     * Gracefully falls back to WhatsApp picker or system Share sheet if direct `jid` targeting is unsupported.
     */
    fun sendFileToWhatsApp(
        context: Context,
        file: File,
        mimeType: String,
        rawPhone: String? = null,
        caption: String = "",
        defaultCountryCode: String = getDefaultCountryCode(context),
    ): Result<Unit> {
        if (!file.exists()) {
            return Result.failure(IllegalStateException("File not found."))
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val normalized = rawPhone?.takeIf { it.isNotBlank() }?.let { normalizePhone(it, defaultCountryCode) }
        if (normalized != null) {
            saveRecentNumber(context, normalized)
        }

        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in candidates) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                setPackage(pkg)
                putExtra(Intent.EXTRA_STREAM, uri)
                if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
                if (normalized != null) {
                    putExtra("jid", "$normalized@s.whatsapp.net")
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStart(context, intent)) return Result.success(Unit)
        }

        // Graceful fallback: open system Share chooser so user never hits a dead end
        val fallback = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            "Share via",
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return if (tryStart(context, fallback)) {
            Result.success(Unit)
        } else {
            Result.failure(ActivityNotFoundException("No app available to share this file."))
        }
    }

    private fun tryStart(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: Throwable) {
        false
    }
}
