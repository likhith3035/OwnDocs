package com.likhith.auradocs.pipeline

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Suggests crisp human-friendly filenames directly from offline OCR text
 * (e.g. detects "Provisional Certificate", "Aadhaar", "Resume", "Semester Marksheet").
 */
object SmartNamer {

    private val RULES: List<Pair<Regex, String>> = listOf(
        Regex("provisional\\s+certificate", RegexOption.IGNORE_CASE) to "Provisional_Certificate",
        Regex("degree\\s+certificate", RegexOption.IGNORE_CASE) to "Degree_Certificate",
        Regex("transfer\\s+certificate", RegexOption.IGNORE_CASE) to "Transfer_Certificate",
        Regex("bonafide", RegexOption.IGNORE_CASE) to "Bonafide_Certificate",
        Regex("internship", RegexOption.IGNORE_CASE) to "Internship_Certificate",
        Regex("offer\\s+letter", RegexOption.IGNORE_CASE) to "Offer_Letter",
        Regex("hall\\s+ticket|admit\\s+card", RegexOption.IGNORE_CASE) to "Hall_Ticket",
        Regex("mark(?:s)?\\s*(?:memo|sheet)|grade\\s+card", RegexOption.IGNORE_CASE) to "Marks_Memo",
        Regex("aadhaa?r|unique\\s+identification", RegexOption.IGNORE_CASE) to "Aadhaar_Card",
        Regex("permanent\\s+account\\s+number|income\\s+tax\\s+department", RegexOption.IGNORE_CASE) to "PAN_Card",
        Regex("driving\\s+licen[cs]e", RegexOption.IGNORE_CASE) to "Driving_License",
        Regex("passport", RegexOption.IGNORE_CASE) to "Passport_Scan",
        Regex("curriculum\\s+vitae|\\bresume\\b", RegexOption.IGNORE_CASE) to "Resume",
        Regex("tax\\s+invoice|invoice|receipt", RegexOption.IGNORE_CASE) to "Receipt",
    )

    fun suggestName(ocrText: String, nowMs: Long = System.currentTimeMillis()): String? {
        if (ocrText.isBlank()) return null
        val matched = RULES.firstOrNull { (regex, _) -> regex.containsMatchIn(ocrText) }?.second ?: return null
        val stamp = SimpleDateFormat("MMM_yyyy", Locale.US).format(Date(nowMs))
        return "${matched}_$stamp"
    }

    val WATERMARK_PRESETS = listOf(
        "ONLY FOR SIM VERIFICATION",
        "ONLY FOR KYC",
        "ONLY FOR RENTAL AGREEMENT",
        "ONLY FOR JOB APPLICATION",
        "CONFIDENTIAL COPY",
    )
}
