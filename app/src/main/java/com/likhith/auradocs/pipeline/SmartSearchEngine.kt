package com.likhith.auradocs.pipeline

import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.docx.WordDocument
import kotlin.math.min

data class SearchHit<T>(
    val item: T,
    val score: Int,
    val matchHint: String? = null,
)

/**
 * Pure-Kotlin **Intelligent Offline Search Engine** (zero cloud, zero bloat):
 * - Multi-word tokenized matching (order-independent)
 * - Typo-tolerant fuzzy matching (Levenshtein edit distance — `"adhar"` → `"Aadhaar"`, `"pasport"` → `"Passport"`)
 * - Plain-language **intent & synonym expansion** (English + everyday Indian + Telugu keywords)
 * - Ranked scoring (exact title > prefix > folder/mode > synonym > OCR/body text > typo)
 * - Extracts crisp **context snippets** from matched OCR / Word body text so users see *why* a doc matched!
 */
object SmartSearchEngine {

    private val SYNONYM_GROUPS: List<List<String>> = listOf(
        listOf("compress", "reduce", "small", "shrink", "size", "kb", "mb", "limit", "తగ్గించు", "సైజ్", "చిన్నది"),
        listOf("merge", "join", "combine", "attach", "together", "కలుపు", "కలపండి"),
        listOf("split", "cut", "extract", "separate", "pick", "pages", "విడదీయి", "పేజీలు"),
        listOf("passport", "pasport", "visa", "photo", "selfie", "background", "bg", "remove", "పాస్పోర్ట్", "పాస్‌పోర్ట్", "ఫోటో"),
        listOf("sign", "signature", "autograph", "ink", "సంతకం"),
        listOf("id", "aadhaar", "aadhar", "adhar", "pan", "voter", "dl", "license", "card", "front", "back", "ఐడి"),
        listOf("hide", "blur", "mask", "redact", "blackout", "private", "cover", "దాచు"),
        listOf("watermark", "mark", "purpose", "safe", "misuse", "date", "గుర్తు"),
        listOf("lock", "password", "protect", "secure", "encrypt", "లాక్"),
        listOf("unlock", "unprotect", "remove password", "open"),
        listOf("word", "docx", "doc", "resume", "cv", "letter", "notes", "write", "edit", "assignment", "పత్రం"),
        listOf("convert", "change", "turn", "format", "jpg", "png", "webp", "txt", "csv", "md", "మార్చు"),
        listOf("dark", "black", "white", "ink", "toner", "invert", "slide", "ppt", "నల్ల", "తెలుపు"),
        listOf("number", "page no", "footer", "header", "roll", "నెంబర్"),
        listOf("nup", "2 in 1", "4 in 1", "6 in 1", "print", "slides", "paper", "save money"),
        listOf("whatsapp", "wa", "send", "share", "chat", "number", "contact", "పంపండి"),
        listOf("exam", "ssc", "upsc", "gate", "appsc", "tspsc", "railway", "form", "portal", "upload", "పరీక్ష"),
        listOf("certificate", "cert", "marksheet", "memo", "degree", "provisional", "bonafide"),
    )

    private val WORD_TO_SYNONYMS: Map<String, Set<String>> by lazy {
        val map = mutableMapOf<String, MutableSet<String>>()
        for (group in SYNONYM_GROUPS) {
            val lowered = group.map { it.lowercase() }
            for (term in lowered) {
                val bucket = map.getOrPut(term) { mutableSetOf() }
                bucket.addAll(lowered)
            }
        }
        map
    }

    /** Returns a relevance score `> 0` if [query] matches the candidate fields, or `0` if no match. */
    fun scoreFields(
        query: String,
        title: String,
        secondary: String = "",
        bodyText: String = "",
        keywords: String = "",
    ): Int {
        val raw = query.trim().lowercase().replace("\u200C", "").replace("\u200D", "")
        if (raw.isEmpty()) return 1

        val titleL = title.lowercase()
        val secL = secondary.lowercase()
        val bodyL = bodyText.lowercase()
        val kwL = keywords.lowercase()
        val combinedTokens = tokenize("$titleL $secL $kwL")
        val bodyTokens = if (bodyL.isNotBlank()) tokenize(bodyL) else emptyList()

        val queryTokens = tokenize(raw)
        if (queryTokens.isEmpty()) return 0

        var total = 0
        if (titleL == raw) total += 140
        else if (titleL.startsWith(raw)) total += 100
        else if (titleL.contains(raw)) total += 80

        for (qt in queryTokens) {
            var tokenScore = 0

            // 1. Direct match on title / secondary / keywords
            if (titleL.contains(qt)) tokenScore = maxOf(tokenScore, 65)
            else if (secL.contains(qt) || kwL.contains(qt)) tokenScore = maxOf(tokenScore, 45)
            else if (bodyL.contains(qt)) tokenScore = maxOf(tokenScore, 36)

            // 2. Synonym / intent expansion (handles everyday words + Telugu terms!)
            if (tokenScore == 0) {
                val syns = expandedSynonyms(qt)
                if (syns.any { s -> titleL.contains(s) || secL.contains(s) || kwL.contains(s) }) {
                    tokenScore = maxOf(tokenScore, 42)
                } else if (bodyL.isNotBlank() && syns.any { s -> bodyL.contains(s) }) {
                    tokenScore = maxOf(tokenScore, 28)
                }
            }

            // 3. Fuzzy typo match (Levenshtein distance <= 1 for short, <= 2 for 6+ chars)
            if (tokenScore == 0 && qt.length >= 4) {
                val maxDist = if (qt.length >= 6) 2 else 1
                if (combinedTokens.any { isFuzzyMatch(qt, it, maxDist) }) {
                    tokenScore = maxOf(tokenScore, 26)
                } else if (bodyTokens.any { isFuzzyMatch(qt, it, maxDist) }) {
                    tokenScore = maxOf(tokenScore, 18)
                }
            }

            // Every query token should contribute (multi-word AND semantics)
            if (tokenScore == 0) return 0
            total += tokenScore
        }
        return total
    }

    /** Ranks matching scanned Vault documents with an optional OCR context snippet. */
    fun searchDocuments(docs: List<AuraDocument>, query: String): List<SearchHit<AuraDocument>> {
        val q = query.trim()
        if (q.isEmpty()) return docs.map { SearchHit(it, 1, null) }
        return docs.mapNotNull { doc ->
            val ocrAll = doc.pages.joinToString(" ") { it.ocrText }
            val score = scoreFields(
                query = q,
                title = doc.title,
                secondary = "${doc.folder} ${doc.mode.label} ${doc.mode.shortLabel}",
                bodyText = ocrAll,
                keywords = if (doc.locked) "locked password protected" else "",
            )
            if (score <= 0) null
            else {
                val hint = if (!doc.title.contains(q, true) && ocrAll.isNotBlank()) {
                    extractSnippet(ocrAll, q)
                } else {
                    null
                }
                SearchHit(doc, score + if (doc.pinned) 8 else 0, hint)
            }
        }.sortedWith(compareByDescending<SearchHit<AuraDocument>> { it.score }.thenByDescending { it.item.updatedAtMs })
    }

    /** Ranks matching Word Studio documents with an optional body text snippet. */
    fun searchWordDocuments(docs: List<WordDocument>, query: String): List<SearchHit<WordDocument>> {
        val q = query.trim()
        if (q.isEmpty()) return docs.map { SearchHit(it, 1, null) }
        return docs.mapNotNull { w ->
            val body = w.blocks.joinToString(" ") { it.text }
            val score = scoreFields(
                query = q,
                title = w.title,
                secondary = "${w.folder} word docx document",
                bodyText = body,
            )
            if (score <= 0) null
            else {
                val hint = if (!w.title.contains(q, true) && body.isNotBlank()) extractSnippet(body, q) else null
                SearchHit(w, score + if (w.pinned) 8 else 0, hint)
            }
        }.sortedWith(compareByDescending<SearchHit<WordDocument>> { it.score }.thenByDescending { it.item.updatedAtMs })
    }

    /** Convenience boolean helper for filtering tools cleanly. */
    fun matchesTool(query: String, title: String, subtitle: String, extraKeywords: String = ""): Boolean =
        scoreFields(query, title = title, secondary = subtitle, keywords = extraKeywords) > 0

    /** Extracts a compact 52-char snippet centered around the first matching word. */
    fun extractSnippet(text: String, query: String): String? {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        val lower = clean.lowercase()
        val qt = tokenize(query.lowercase()).firstOrNull { lower.contains(it) } ?: return null
        val idx = lower.indexOf(qt)
        if (idx < 0) return null
        val start = (idx - 16).coerceAtLeast(0)
        val end = (idx + qt.length + 28).coerceAtMost(clean.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < clean.length) "…" else ""
        return "$prefix${clean.substring(start, end).trim()}$suffix"
    }

    private fun expandedSynonyms(token: String): Set<String> {
        val direct = WORD_TO_SYNONYMS[token]
        if (direct != null) return direct
        // Prefix lookup helps partial typing like "compres" or "pasport"
        val out = mutableSetOf<String>()
        for ((k, group) in WORD_TO_SYNONYMS) {
            if (k.length >= 4 && token.length >= 3 && (k.startsWith(token) || token.startsWith(k))) {
                out.addAll(group)
            }
        }
        return out
    }

    private fun tokenize(input: String): List<String> =
        input.lowercase()
            .replace("\u200C", "")
            .replace("\u200D", "")
            .split(Regex("[\\s.,;:!?()\\[\\]{}'\"/\\\\\\-–—_·|]+"))
            .filter { it.isNotBlank() }

    private fun isFuzzyMatch(a: String, b: String, maxDist: Int): Boolean {
        if (b.length < 3 || kotlin.math.abs(a.length - b.length) > maxDist) return false
        return levenshtein(a, b, maxDist) <= maxDist
    }

    /** Fast banded Levenshtein distance stopping early above [limit]. */
    fun levenshtein(a: String, b: String, limit: Int = 3): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            var rowMin = cur[0]
            val ca = a[i - 1]
            for (j in 1..b.length) {
                val cost = if (ca == b[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
                if (cur[j] < rowMin) rowMin = cur[j]
            }
            if (rowMin > limit) return limit + 1
            val tmp = prev; prev = cur; cur = tmp
        }
        return prev[b.length]
    }
}
