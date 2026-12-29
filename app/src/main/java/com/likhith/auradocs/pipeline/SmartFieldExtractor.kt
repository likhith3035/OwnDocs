package com.likhith.auradocs.pipeline

/**
 * Pure-Kotlin **Smart Contact & ID Field Extractor**.
 * Pulls actionable fields out of any scanned page's offline OCR text:
 * **Phone**, **Email**, **PAN**, **IFSC**, **UPI ID**, **URL**, and **Dates**.
 */
enum class ExtractedFieldType(val label: String) {
    PHONE("Phone"),
    EMAIL("Email"),
    PAN("PAN"),
    IFSC("IFSC"),
    UPI("UPI ID"),
    URL("Link"),
    DATE("Date"),
}

data class ExtractedField(
    val type: ExtractedFieldType,
    val value: String,
)

object SmartFieldExtractor {
    private val EMAIL_RE = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val PHONE_RE = Regex("(?:\\+91[\\s-]?)?[6-9]\\d{4}[\\s-]?\\d{5}")
    private val PAN_RE = Regex("\\b[A-Z]{5}[0-9]{4}[A-Z]\\b")
    private val IFSC_RE = Regex("\\b[A-Z]{4}0[A-Z0-9]{6}\\b")
    private val UPI_RE = Regex("\\b[a-zA-Z0-9._-]{3,}@[a-zA-Z]{3,}\\b")
    private val URL_RE = Regex("https?://[^\\s]+|www\\.[A-Za-z0-9.-]+\\.[A-Za-z]{2,}[^\\s]*")
    private val DATE_RE = Regex("\\b\\d{2}[/-]\\d{2}[/-]\\d{4}\\b")

    fun extractAll(text: String): List<ExtractedField> {
        if (text.isBlank()) return emptyList()
        val results = LinkedHashSet<ExtractedField>()
        EMAIL_RE.findAll(text).forEach { results.add(ExtractedField(ExtractedFieldType.EMAIL, it.value)) }
        val emails = results.filter { it.type == ExtractedFieldType.EMAIL }.map { it.value }.toSet()
        UPI_RE.findAll(text).forEach { m ->
            if (!emails.contains(m.value) && !m.value.endsWith(".com", true) && !m.value.endsWith(".in", true) && !m.value.endsWith(".org", true)) {
                results.add(ExtractedField(ExtractedFieldType.UPI, m.value))
            }
        }
        PHONE_RE.findAll(text).forEach { results.add(ExtractedField(ExtractedFieldType.PHONE, it.value.trim())) }
        PAN_RE.findAll(text).forEach { results.add(ExtractedField(ExtractedFieldType.PAN, it.value)) }
        IFSC_RE.findAll(text).forEach { results.add(ExtractedField(ExtractedFieldType.IFSC, it.value)) }
        URL_RE.findAll(text).forEach { results.add(ExtractedField(ExtractedFieldType.URL, it.value.trimEnd('.', ','))) }
        DATE_RE.findAll(text).forEach { results.add(ExtractedField(ExtractedFieldType.DATE, it.value)) }
        return results.toList().take(20)
    }
}
