package com.likhith.auradocs.docx

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class DocBlockType(val label: String, val shortLabel: String) {
    TITLE("Title", "Title"),
    HEADING1("Heading 1", "H1"),
    HEADING2("Heading 2", "H2"),
    HEADING3("Heading 3", "H3"),
    PARAGRAPH("Paragraph", "Text"),
    BULLET("Bullet List", "• List"),
    NUMBERED("Numbered List", "1. List"),
    CHECKLIST("Checklist", "☑ Task"),
    DIVIDER("Divider", "Line"),
    PAGE_BREAK("Page Break", "Break"),
    TABLE("Table", "Table"),
    IMAGE("Image", "Image"),
}

@Serializable
enum class DocAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
    JUSTIFY("Justify"),
}

@Serializable
data class DocBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: DocBlockType = DocBlockType.PARAGRAPH,
    val text: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val checked: Boolean = false,
    val align: DocAlign = DocAlign.LEFT,
    val colorHex: Long = 0xFF111827L,
    val tableRows: List<List<String>> = emptyList(),
    val imagePath: String? = null,
)

@Serializable
data class WordDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Document",
    val blocks: List<DocBlock> = listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val folder: String = "",
    val pinned: Boolean = false,
    val locked: Boolean = false,
    /** Optional real OOXML running header & footer printed on every exported A4 page. */
    val headerText: String = "",
    val footerText: String = "",
) {
    fun wordCount(): Int = blocks.sumOf { b ->
        when (b.type) {
            DocBlockType.TABLE -> b.tableRows.sumOf { row -> row.sumOf { countWords(it) } }
            DocBlockType.DIVIDER, DocBlockType.PAGE_BREAK, DocBlockType.IMAGE -> 0
            else -> countWords(b.text)
        }
    }

    fun charCount(): Int = blocks.sumOf { b ->
        when (b.type) {
            DocBlockType.TABLE -> b.tableRows.sumOf { row -> row.sumOf { it.length } }
            DocBlockType.DIVIDER, DocBlockType.PAGE_BREAK, DocBlockType.IMAGE -> 0
            else -> b.text.length
        }
    }

    fun estimatedPages(): Int {
        val breaks = blocks.count { it.type == DocBlockType.PAGE_BREAK }
        val byWords = kotlin.math.ceil(wordCount().coerceAtLeast(1) / 380.0).toInt()
        return maxOf(1, breaks + 1, byWords)
    }

    fun readingTimeMinutes(): Int = maxOf(1, kotlin.math.ceil(wordCount() / 200.0).toInt())

    fun matchesQuery(query: String): Boolean {
        if (query.isBlank()) return true
        val q = query.trim()
        return title.contains(q, ignoreCase = true) ||
            folder.contains(q, ignoreCase = true) ||
            blocks.any { it.text.contains(q, ignoreCase = true) }
    }

    private fun countWords(s: String): Int =
        s.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
}

data class WordTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val createDoc: () -> WordDocument,
)

object WordTemplates {
    val ALL: List<WordTemplate> = listOf(
        WordTemplate(
            id = "blank",
            title = "Blank Document",
            subtitle = "Clean empty page ready to write",
            createDoc = {
                WordDocument(
                    title = "Untitled Document",
                    blocks = listOf(
                        DocBlock(type = DocBlockType.TITLE, text = ""),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = ""),
                    ),
                )
            },
        ),
        WordTemplate(
            id = "resume",
            title = "Fresher Resume",
            subtitle = "ATS-friendly B.Tech / graduate CV",
            createDoc = {
                WordDocument(
                    title = "My Resume",
                    folder = "Resumes",
                    blocks = listOf(
                        DocBlock(type = DocBlockType.TITLE, text = "YOUR FULL NAME", align = DocAlign.CENTER, bold = true),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "City, India  |  +91 XXXXX XXXXX  |  email@example.com  |  github.com/username", align = DocAlign.CENTER),
                        DocBlock(type = DocBlockType.DIVIDER),
                        DocBlock(type = DocBlockType.HEADING2, text = "SUMMARY", bold = true),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Final-year B.Tech student passionate about building fast, reliable mobile and backend software."),
                        DocBlock(type = DocBlockType.HEADING2, text = "EDUCATION", bold = true),
                        DocBlock(
                            type = DocBlockType.TABLE,
                            tableRows = listOf(
                                listOf("Degree", "Institution", "Year", "CGPA / %"),
                                listOf("B.Tech (CSE)", "University / College Name", "2023–2027", "8.5 CGPA"),
                                listOf("Intermediate (MPC)", "Junior College Name", "2021–2023", "95%"),
                            ),
                        ),
                        DocBlock(type = DocBlockType.HEADING2, text = "PROJECTS", bold = true),
                        DocBlock(type = DocBlockType.BULLET, text = "AuraDocs — 100% offline Android document scanner, converter, and Word editor (Kotlin, Jetpack Compose)."),
                        DocBlock(type = DocBlockType.BULLET, text = "Project Name — Describe problem solved, stack used, and measurable result."),
                        DocBlock(type = DocBlockType.HEADING2, text = "SKILLS", bold = true),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Kotlin, Java, Python, Jetpack Compose, SQL, Git, Android Studio, REST APIs"),
                    ),
                )
            },
        ),
        WordTemplate(
            id = "leave_letter",
            title = "Leave Letter",
            subtitle = "College / office formal leave request",
            createDoc = {
                WordDocument(
                    title = "Leave Letter",
                    blocks = listOf(
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Date: DD MMM YYYY", align = DocAlign.RIGHT),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "To,\nThe Head of Department / Manager,\nDepartment / Organization Name,\nCity."),
                        DocBlock(type = DocBlockType.HEADING3, text = "Subject: Request for Leave", bold = true),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Respected Sir/Madam,"),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "I kindly request leave from [Start Date] to [End Date] due to [reason]. I will ensure all pending work is caught up promptly upon my return."),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Thank you for your understanding."),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Yours sincerely,\n[Your Name]\n[Roll No / Employee ID]"),
                    ),
                )
            },
        ),
        WordTemplate(
            id = "bonafide",
            title = "Bonafide Request",
            subtitle = "Certificate request letter to Principal",
            createDoc = {
                WordDocument(
                    title = "Bonafide Certificate Request",
                    folder = "BTech Certs",
                    blocks = listOf(
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Date: DD MMM YYYY", align = DocAlign.RIGHT),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "To,\nThe Principal,\nCollege Name,\nCity."),
                        DocBlock(type = DocBlockType.HEADING3, text = "Subject: Request for Bonafide Certificate", bold = true),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Respected Sir/Madam,"),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "I am [Your Name], Roll No. [Roll Number], studying in [Year/Branch]. I kindly request you to issue a Bonafide Certificate for the purpose of [Scholarship / Bank / Passport / Internship]."),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "I shall be grateful for your kind assistance."),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Yours faithfully,\n[Your Name]\n[Phone Number]"),
                    ),
                )
            },
        ),
        WordTemplate(
            id = "assignment",
            title = "Assignment / Lab Report",
            subtitle = "Clean cover header + structured sections",
            createDoc = {
                WordDocument(
                    title = "Assignment Report",
                    folder = "Semester Notes",
                    blocks = listOf(
                        DocBlock(type = DocBlockType.TITLE, text = "ASSIGNMENT TITLE", align = DocAlign.CENTER, bold = true),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Submitted by: [Your Name]  |  Roll No: [XXXX]  |  Branch: CSE", align = DocAlign.CENTER),
                        DocBlock(type = DocBlockType.DIVIDER),
                        DocBlock(type = DocBlockType.HEADING2, text = "1. Objective", bold = true),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "State the main goal of this assignment or experiment."),
                        DocBlock(type = DocBlockType.HEADING2, text = "2. Key Points / Procedure", bold = true),
                        DocBlock(type = DocBlockType.NUMBERED, text = "Step one description."),
                        DocBlock(type = DocBlockType.NUMBERED, text = "Step two description."),
                        DocBlock(type = DocBlockType.HEADING2, text = "3. Conclusion", bold = true),
                        DocBlock(type = DocBlockType.PARAGRAPH, text = "Summarize your findings and takeaways."),
                    ),
                )
            },
        ),
        WordTemplate(
            id = "meeting_notes",
            title = "Notes & Checklist",
            subtitle = "Quick bullets and actionable tasks",
            createDoc = {
                WordDocument(
                    title = "Meeting Notes",
                    blocks = listOf(
                        DocBlock(type = DocBlockType.TITLE, text = "Meeting / Study Notes", bold = true),
                        DocBlock(type = DocBlockType.HEADING2, text = "Summary", bold = true),
                        DocBlock(type = DocBlockType.BULLET, text = "Main discussion point"),
                        DocBlock(type = DocBlockType.HEADING2, text = "Action Items", bold = true),
                        DocBlock(type = DocBlockType.CHECKLIST, text = "First follow-up task", checked = false),
                        DocBlock(type = DocBlockType.CHECKLIST, text = "Second follow-up task", checked = false),
                    ),
                )
            },
        ),
    )
}
