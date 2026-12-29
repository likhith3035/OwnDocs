package com.likhith.auradocs.docx

/**
 * Pure-Kotlin inline rich-text run parser for **mixed formatting inside one paragraph**:
 * supports `**bold**`, `*italic*`, `__underline__`, and `~~strikethrough~~` seamlessly
 * without requiring any external rich-text library.
 */
object InlineMarkupParser {

    data class TextRun(
        val text: String,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strikethrough: Boolean = false,
    )

    private val TOKEN_REGEX = Regex(
        "(\\*\\*[^*]+\\*\\*)|(__[^_]+__)|(~~[^~]+~~)|(\\*[^*]+\\*)",
    )

    fun parseRuns(
        rawText: String,
        baseBold: Boolean = false,
        baseItalic: Boolean = false,
        baseUnderline: Boolean = false,
        baseStrike: Boolean = false,
    ): List<TextRun> {
        if (rawText.isEmpty()) return listOf(TextRun("", baseBold, baseItalic, baseUnderline, baseStrike))
        val runs = mutableListOf<TextRun>()
        var cursor = 0
        for (match in TOKEN_REGEX.findAll(rawText)) {
            if (match.range.first > cursor) {
                runs.add(
                    TextRun(
                        text = rawText.substring(cursor, match.range.first),
                        bold = baseBold,
                        italic = baseItalic,
                        underline = baseUnderline,
                        strikethrough = baseStrike,
                    ),
                )
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") ->
                    runs.add(TextRun(token.substring(2, token.length - 2), true, baseItalic, baseUnderline, baseStrike))
                token.startsWith("__") && token.endsWith("__") ->
                    runs.add(TextRun(token.substring(2, token.length - 2), baseBold, baseItalic, true, baseStrike))
                token.startsWith("~~") && token.endsWith("~~") ->
                    runs.add(TextRun(token.substring(2, token.length - 2), baseBold, baseItalic, baseUnderline, true))
                token.startsWith("*") && token.endsWith("*") ->
                    runs.add(TextRun(token.substring(1, token.length - 1), baseBold, true, baseUnderline, baseStrike))
            }
            cursor = match.range.last + 1
        }
        if (cursor < rawText.length) {
            runs.add(
                TextRun(
                    text = rawText.substring(cursor),
                    bold = baseBold,
                    italic = baseItalic,
                    underline = baseUnderline,
                    strikethrough = baseStrike,
                ),
            )
        }
        return runs.ifEmpty { listOf(TextRun(rawText, baseBold, baseItalic, baseUnderline, baseStrike)) }
    }
}
