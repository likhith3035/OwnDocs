package com.likhith.auradocs.docx

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Pure-Kotlin OOXML (`.docx`) reader & writer (ZERO Apache POI bloat!).
 * Produces standards-compliant `.docx` packages opening cleanly in Microsoft Word & Google Docs.
 */
object DocxCodec {

    private const val W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    private const val R_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    /** Writes a [WordDocument] into a real `.docx` ZIP package with styles, tables, lists, and embedded images. */
    fun writeDocx(doc: WordDocument, outFile: File): File {
        val mediaItems = mutableListOf<Triple<String, String, File>>() // (rId, zipName, srcFile)
        doc.blocks.forEach { block ->
            if (block.type == DocBlockType.IMAGE && !block.imagePath.isNullOrBlank()) {
                val f = File(block.imagePath)
                if (f.exists()) {
                    val idx = mediaItems.size + 1
                    val ext = f.extension.lowercase().let { if (it == "png") "png" else "jpg" }
                    mediaItems.add(Triple("rIdImg$idx", "media/image$idx.$ext", f))
                }
            }
        }
        var mediaCursor = 0
        val hasHeader = doc.headerText.isNotBlank()
        val hasFooter = doc.footerText.isNotBlank()
        val xmlBody = buildString {
            var numberedCounter = 1
            for (block in doc.blocks) {
                if (block.type != DocBlockType.NUMBERED) numberedCounter = 1
                when (block.type) {
                    DocBlockType.PAGE_BREAK -> {
                        append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>")
                    }
                    DocBlockType.DIVIDER -> {
                        append(
                            "<w:p><w:pPr><w:pBdr>" +
                                "<w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"4\" w:color=\"CBD5E1\"/>" +
                                "</w:pBdr></w:pPr></w:p>",
                        )
                    }
                    DocBlockType.TABLE -> {
                        append(renderTableXml(block.tableRows))
                    }
                    DocBlockType.IMAGE -> {
                        val item = mediaItems.getOrNull(mediaCursor)
                        if (item != null) {
                            mediaCursor++
                            append(renderImageParagraphXml(item.first, mediaCursor))
                        }
                    }
                    else -> {
                        val prefix = when (block.type) {
                            DocBlockType.BULLET -> "•  "
                            DocBlockType.NUMBERED -> "${numberedCounter++}.  "
                            DocBlockType.CHECKLIST -> if (block.checked) "☑  " else "☐  "
                            else -> ""
                        }
                        append(renderParagraphXml(block, prefix))
                    }
                }
            }
            // Standard A4 section properties with optional running Header/Footer references
            append("<w:sectPr>")
            if (hasHeader) append("<w:headerReference w:type=\"default\" r:id=\"rIdHeader1\"/>")
            if (hasFooter) append("<w:footerReference w:type=\"default\" r:id=\"rIdFooter1\"/>")
            append("<w:pgSz w:w=\"11906\" w:h=\"16838\"/>")
            append("<w:pgMar w:top=\"1080\" w:right=\"1080\" w:bottom=\"1080\" w:left=\"1080\"/>")
            append("</w:sectPr>")
        }

        val documentXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<w:document xmlns:w=\"$W_NS\" xmlns:r=\"$R_NS\" " +
            "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\" " +
            "xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" " +
            "xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">" +
            "<w:body>$xmlBody</w:body></w:document>"

        val contentTypes = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
            append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
            append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
            if (mediaItems.any { it.second.endsWith(".jpg") }) {
                append("<Default Extension=\"jpg\" ContentType=\"image/jpeg\"/>")
            }
            if (mediaItems.any { it.second.endsWith(".png") }) {
                append("<Default Extension=\"png\" ContentType=\"image/png\"/>")
            }
            append("<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>")
            if (hasHeader) {
                append("<Override PartName=\"/word/header1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml\"/>")
            }
            if (hasFooter) {
                append("<Override PartName=\"/word/footer1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/>")
            }
            append("</Types>")
        }

        val rootRels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>" +
            "</Relationships>"

        val docRels = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
            if (hasHeader) {
                append("<Relationship Id=\"rIdHeader1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/header\" Target=\"header1.xml\"/>")
            }
            if (hasFooter) {
                append("<Relationship Id=\"rIdFooter1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer\" Target=\"footer1.xml\"/>")
            }
            mediaItems.forEach { (rId, target, _) ->
                append("<Relationship Id=\"$rId\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"$target\"/>")
            }
            append("</Relationships>")
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putXmlEntry(zos, "[Content_Types].xml", contentTypes)
            putXmlEntry(zos, "_rels/.rels", rootRels)
            putXmlEntry(zos, "word/_rels/document.xml.rels", docRels)
            putXmlEntry(zos, "word/document.xml", documentXml)
            if (hasHeader) {
                putXmlEntry(
                    zos,
                    "word/header1.xml",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:hdr xmlns:w=\"$W_NS\"><w:p><w:pPr><w:jc w:val=\"right\"/></w:pPr><w:r><w:rPr><w:color w:val=\"64748B\"/><w:sz w:val=\"18\"/></w:rPr><w:t xml:space=\"preserve\">${escapeXml(doc.headerText)}</w:t></w:r></w:p></w:hdr>",
                )
            }
            if (hasFooter) {
                putXmlEntry(
                    zos,
                    "word/footer1.xml",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:ftr xmlns:w=\"$W_NS\"><w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:r><w:rPr><w:color w:val=\"64748B\"/><w:sz w:val=\"18\"/></w:rPr><w:t xml:space=\"preserve\">${escapeXml(doc.footerText)}</w:t></w:r></w:p></w:ftr>",
                )
            }
            mediaItems.forEach { (_, zipName, srcFile) ->
                zos.putNextEntry(ZipEntry("word/$zipName"))
                srcFile.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        return outFile
    }

    /** Reads a real `.docx` stream into an editable [WordDocument] (paragraphs, headings, styles, tables, images). */
    fun readDocx(
        input: InputStream,
        titleFallback: String = "Imported Document",
        mediaOutDir: File? = null,
    ): WordDocument {
        var docXmlBytes: ByteArray? = null
        var relsBytes: ByteArray? = null
        var headerText = ""
        var footerText = ""
        val extractedMedia = mutableMapOf<String, File>()

        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    when {
                        entry.name == "word/document.xml" -> docXmlBytes = zis.readBytes()
                        entry.name == "word/_rels/document.xml.rels" -> relsBytes = zis.readBytes()
                        entry.name == "word/header1.xml" -> headerText = extractPlainTextFromXml(zis.readBytes())
                        entry.name == "word/footer1.xml" -> footerText = extractPlainTextFromXml(zis.readBytes())
                        entry.name.startsWith("word/media/") && mediaOutDir != null -> {
                            mediaOutDir.mkdirs()
                            val safeName = File(entry.name).name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                            val dst = File(mediaOutDir, "${UUID.randomUUID().toString().take(8)}_$safeName")
                            FileOutputStream(dst).use { zis.copyTo(it) }
                            extractedMedia[entry.name.removePrefix("word/")] = dst
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val xml = docXmlBytes ?: error("Invalid .docx file (missing word/document.xml)")
        val relMap = relsBytes?.let { parseRelationships(it) }.orEmpty()
        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val dom = dbf.newDocumentBuilder().parse(xml.inputStream())
        val body = dom.getElementsByTagNameNS("*", "body").item(0) as? Element
            ?: return WordDocument(title = titleFallback)

        val blocks = mutableListOf<DocBlock>()
        val children = body.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType != Node.ELEMENT_NODE) continue
            val el = node as Element
            when (el.localName) {
                "p" -> parseParagraphElement(el, relMap, extractedMedia)?.let { blocks.add(it) }
                "tbl" -> {
                    val rows = parseTableElement(el)
                    if (rows.isNotEmpty()) blocks.add(DocBlock(type = DocBlockType.TABLE, tableRows = rows))
                }
            }
        }

        if (blocks.isEmpty()) blocks.add(DocBlock(type = DocBlockType.PARAGRAPH, text = ""))
        val inferredTitle = blocks.firstOrNull { it.type == DocBlockType.TITLE || it.type == DocBlockType.HEADING1 }
            ?.text?.take(48)?.ifBlank { null }
            ?: titleFallback.removeSuffix(".docx").removeSuffix(".DOCX")
        return WordDocument(
            title = inferredTitle,
            blocks = blocks,
            headerText = headerText,
            footerText = footerText,
        )
    }

    fun toPlainText(doc: WordDocument): String = buildString {
        var num = 1
        doc.blocks.forEach { b ->
            if (b.type != DocBlockType.NUMBERED) num = 1
            when (b.type) {
                DocBlockType.DIVIDER -> appendLine("────────────────────────────────")
                DocBlockType.PAGE_BREAK -> appendLine("\n--- Page Break ---\n")
                DocBlockType.BULLET -> appendLine("• ${b.text}")
                DocBlockType.NUMBERED -> appendLine("${num++}. ${b.text}")
                DocBlockType.CHECKLIST -> appendLine("${if (b.checked) "[x]" else "[ ]"} ${b.text}")
                DocBlockType.TABLE -> b.tableRows.forEach { row -> appendLine(row.joinToString(" | ")) }
                DocBlockType.IMAGE -> appendLine("[Image]")
                else -> appendLine(b.text)
            }
        }
    }.trim()

    fun toMarkdown(doc: WordDocument): String = buildString {
        var num = 1
        doc.blocks.forEach { b ->
            if (b.type != DocBlockType.NUMBERED) num = 1
            when (b.type) {
                DocBlockType.TITLE -> appendLine("# ${b.text}\n")
                DocBlockType.HEADING1 -> appendLine("# ${b.text}\n")
                DocBlockType.HEADING2 -> appendLine("## ${b.text}\n")
                DocBlockType.HEADING3 -> appendLine("### ${b.text}\n")
                DocBlockType.BULLET -> appendLine("- ${b.text}")
                DocBlockType.NUMBERED -> appendLine("${num++}. ${b.text}")
                DocBlockType.CHECKLIST -> appendLine("- ${if (b.checked) "[x]" else "[ ]"} ${b.text}")
                DocBlockType.DIVIDER -> appendLine("\n---\n")
                DocBlockType.PAGE_BREAK -> appendLine("\n---\n")
                DocBlockType.TABLE -> {
                    b.tableRows.forEachIndexed { rIdx, row ->
                        appendLine("| ${row.joinToString(" | ")} |")
                        if (rIdx == 0) appendLine("| ${row.joinToString(" | ") { "---" }} |")
                    }
                    appendLine()
                }
                DocBlockType.IMAGE -> appendLine("![Image](${b.imagePath ?: ""})\n")
                DocBlockType.PARAGRAPH -> {
                    var t = b.text
                    if (b.bold) t = "**$t**"
                    if (b.italic) t = "*$t*"
                    appendLine("$t\n")
                }
            }
        }
    }.trim()

    fun toHtml(doc: WordDocument): String = buildString {
        append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>${escapeXml(doc.title)}</title>")
        append("<style>body{font-family:system-ui,sans-serif;max-width:760px;margin:32px auto;padding:0 20px;line-height:1.6;color:#111}table{border-collapse:collapse;width:100%;margin:12px 0}th,td{border:1px solid #cbd5e1;padding:8px;text-align:left}hr{border:none;border-top:1px solid #cbd5e1;margin:20px 0}</style></head><body>")
        var num = 1
        doc.blocks.forEach { b ->
            if (b.type != DocBlockType.NUMBERED) num = 1
            val txt = escapeXml(b.text).replace("\n", "<br/>")
            val styled = buildString {
                var inner = txt
                if (b.bold) inner = "<strong>$inner</strong>"
                if (b.italic) inner = "<em>$inner</em>"
                if (b.underline) inner = "<u>$inner</u>"
                if (b.strikethrough) inner = "<s>$inner</s>"
                append(inner)
            }
            val alignAttr = if (b.align != DocAlign.LEFT) " style=\"text-align:${b.align.name.lowercase()}\"" else ""
            when (b.type) {
                DocBlockType.TITLE -> append("<h1$alignAttr>$styled</h1>")
                DocBlockType.HEADING1 -> append("<h1$alignAttr>$styled</h1>")
                DocBlockType.HEADING2 -> append("<h2$alignAttr>$styled</h2>")
                DocBlockType.HEADING3 -> append("<h3$alignAttr>$styled</h3>")
                DocBlockType.BULLET -> append("<p$alignAttr>• $styled</p>")
                DocBlockType.NUMBERED -> append("<p$alignAttr>${num++}. $styled</p>")
                DocBlockType.CHECKLIST -> append("<p$alignAttr>${if (b.checked) "☑" else "☐"} $styled</p>")
                DocBlockType.DIVIDER -> append("<hr/>")
                DocBlockType.PAGE_BREAK -> append("<hr style=\"page-break-after:always\"/>")
                DocBlockType.TABLE -> {
                    append("<table>")
                    b.tableRows.forEachIndexed { rIdx, row ->
                        val tag = if (rIdx == 0) "th" else "td"
                        append("<tr>${row.joinToString("") { "<$tag>${escapeXml(it)}</$tag>" }}</tr>")
                    }
                    append("</table>")
                }
                DocBlockType.IMAGE -> append("<p>[Embedded Image]</p>")
                DocBlockType.PARAGRAPH -> append("<p$alignAttr>$styled</p>")
            }
        }
        append("</body></html>")
    }

    fun fromPlainText(title: String, raw: String): WordDocument {
        val blocks = raw.replace("\r\n", "\n")
            .split("\n\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { chunk ->
                when {
                    chunk.startsWith("• ") || chunk.startsWith("- ") -> DocBlock(type = DocBlockType.BULLET, text = chunk.drop(2).trim())
                    else -> DocBlock(type = DocBlockType.PARAGRAPH, text = chunk)
                }
            }
            .ifEmpty { listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")) }
        return WordDocument(title = title.ifBlank { "Imported Text" }, blocks = blocks)
    }

    fun fromMarkdown(title: String, md: String): WordDocument {
        val blocks = mutableListOf<DocBlock>()
        md.replace("\r\n", "\n").lines().forEach { rawLine ->
            val line = rawLine.trimEnd()
            when {
                line.isBlank() -> Unit
                line.startsWith("### ") -> blocks.add(DocBlock(type = DocBlockType.HEADING3, text = line.drop(4), bold = true))
                line.startsWith("## ") -> blocks.add(DocBlock(type = DocBlockType.HEADING2, text = line.drop(3), bold = true))
                line.startsWith("# ") -> blocks.add(DocBlock(type = DocBlockType.HEADING1, text = line.drop(2), bold = true))
                line.trim() == "---" -> blocks.add(DocBlock(type = DocBlockType.DIVIDER))
                line.startsWith("- [x] ", ignoreCase = true) -> blocks.add(DocBlock(type = DocBlockType.CHECKLIST, text = line.drop(6), checked = true))
                line.startsWith("- [ ] ") -> blocks.add(DocBlock(type = DocBlockType.CHECKLIST, text = line.drop(6), checked = false))
                line.startsWith("- ") || line.startsWith("* ") -> blocks.add(DocBlock(type = DocBlockType.BULLET, text = line.drop(2)))
                Regex("^\\d+\\.\\s+").containsMatchIn(line) -> blocks.add(DocBlock(type = DocBlockType.NUMBERED, text = line.replaceFirst(Regex("^\\d+\\.\\s+"), "")))
                else -> blocks.add(DocBlock(type = DocBlockType.PARAGRAPH, text = line))
            }
        }
        return WordDocument(
            title = title.ifBlank { "Imported Markdown" },
            blocks = blocks.ifEmpty { listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")) },
        )
    }

    fun fromCsv(title: String, csv: String): WordDocument {
        val rows = csv.replace("\r\n", "\n")
            .lines()
            .filter { it.isNotBlank() }
            .map { parseCsvLine(it) }
        val blocks = buildList {
            add(DocBlock(type = DocBlockType.TITLE, text = title.ifBlank { "CSV Table" }, bold = true))
            if (rows.isNotEmpty()) {
                add(DocBlock(type = DocBlockType.TABLE, tableRows = rows))
            }
        }
        return WordDocument(title = title.ifBlank { "CSV Table" }, blocks = blocks)
    }

    private fun parseCsvLine(line: String): List<String> {
        val cells = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    cells.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        cells.add(cur.toString().trim())
        return cells
    }

    private fun renderParagraphXml(b: DocBlock, prefix: String): String {
        val jc = when (b.align) {
            DocAlign.CENTER -> "<w:jc w:val=\"center\"/>"
            DocAlign.RIGHT -> "<w:jc w:val=\"right\"/>"
            DocAlign.JUSTIFY -> "<w:jc w:val=\"both\"/>"
            DocAlign.LEFT -> ""
        }
        val (sizeHalfPt, defaultBold, spaceAfter) = when (b.type) {
            DocBlockType.TITLE -> Triple(44, true, 160)
            DocBlockType.HEADING1 -> Triple(34, true, 140)
            DocBlockType.HEADING2 -> Triple(28, true, 100)
            DocBlockType.HEADING3 -> Triple(24, true, 80)
            else -> Triple(22, false, 100)
        }
        val colorRgb = String.format("%06X", (b.colorHex and 0xFFFFFFL).toInt())
        val parsedRuns = InlineMarkupParser.parseRuns(
            rawText = prefix + b.text,
            baseBold = b.bold || defaultBold,
            baseItalic = b.italic,
            baseUnderline = b.underline,
            baseStrike = b.strikethrough,
        )
        val runsXml = buildString {
            parsedRuns.forEach { run ->
                val bTag = if (run.bold) "<w:b/>" else ""
                val iTag = if (run.italic) "<w:i/>" else ""
                val uTag = if (run.underline) "<w:u w:val=\"single\"/>" else ""
                val sTag = if (run.strikethrough) "<w:strike/>" else ""
                val rPr = "<w:rPr>$bTag$iTag$uTag$sTag<w:color w:val=\"$colorRgb\"/><w:sz w:val=\"$sizeHalfPt\"/></w:rPr>"
                val lines = run.text.split("\n")
                val inner = lines.mapIndexed { idx, line ->
                    val br = if (idx > 0) "<w:br/>" else ""
                    "$br<w:t xml:space=\"preserve\">${escapeXml(line)}</w:t>"
                }.joinToString("")
                append("<w:r>$rPr$inner</w:r>")
            }
        }
        return "<w:p><w:pPr>$jc<w:spacing w:after=\"$spaceAfter\"/></w:pPr>$runsXml</w:p>"
    }

    private fun extractPlainTextFromXml(bytes: ByteArray): String = runCatching {
        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val dom = dbf.newDocumentBuilder().parse(bytes.inputStream())
        val ts = dom.getElementsByTagNameNS("*", "t")
        buildString {
            for (i in 0 until ts.length) append(ts.item(i).textContent)
        }.trim()
    }.getOrDefault("")

    private fun renderTableXml(rows: List<List<String>>): String {
        if (rows.isEmpty()) return ""
        return buildString {
            append("<w:tbl><w:tblPr><w:tblBorders>")
            listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach { side ->
                append("<w:$side w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"94A3B8\"/>")
            }
            append("</w:tblBorders></w:tblPr>")
            rows.forEachIndexed { rIdx, row ->
                append("<w:tr>")
                row.forEach { cell ->
                    val bTag = if (rIdx == 0) "<w:b/>" else ""
                    append("<w:tc><w:p><w:r><w:rPr>$bTag<w:sz w:val=\"20\"/></w:rPr><w:t xml:space=\"preserve\">${escapeXml(cell)}</w:t></w:r></w:p></w:tc>")
                }
                append("</w:tr>")
            }
            append("</w:tbl><w:p/>")
        }
    }

    private fun renderImageParagraphXml(rId: String, docPrId: Int): String {
        // 5.2 inches wide x 3.2 inches tall safe default EMU footprint
        val cx = 4754880L
        val cy = 2926080L
        return "<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:r><w:drawing>" +
            "<wp:inline><wp:extent cx=\"$cx\" cy=\"$cy\"/>" +
            "<wp:docPr id=\"$docPrId\" name=\"Image$docPrId\"/>" +
            "<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">" +
            "<pic:pic><pic:nvPicPr><pic:cNvPr id=\"$docPrId\" name=\"img$docPrId\"/><pic:cNvPicPr/></pic:nvPicPr>" +
            "<pic:blipFill><a:blip r:embed=\"$rId\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>" +
            "<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"$cx\" cy=\"$cy\"/></a:xfrm>" +
            "<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>" +
            "</a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"
    }

    private fun parseRelationships(bytes: ByteArray): Map<String, String> {
        val map = mutableMapOf<String, String>()
        runCatching {
            val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            val dom = dbf.newDocumentBuilder().parse(bytes.inputStream())
            val rels = dom.getElementsByTagNameNS("*", "Relationship")
            for (i in 0 until rels.length) {
                val el = rels.item(i) as Element
                val id = el.getAttribute("Id")
                val target = el.getAttribute("Target")
                if (id.isNotBlank() && target.isNotBlank()) map[id] = target
            }
        }
        return map
    }

    private fun parseParagraphElement(
        p: Element,
        relMap: Map<String, String>,
        media: Map<String, File>,
    ): DocBlock? {
        // Check embedded image blip first
        val blips = p.getElementsByTagNameNS("*", "blip")
        if (blips.length > 0) {
            val blip = blips.item(0) as Element
            val rId = blip.getAttributeNS(R_NS, "embed").ifBlank { blip.getAttribute("r:embed") }
            val target = relMap[rId]
            val file = target?.let { media[it.trimStart('/')] }
            if (file != null) {
                return DocBlock(type = DocBlockType.IMAGE, imagePath = file.absolutePath)
            }
        }

        // Check page break
        val brNodes = p.getElementsByTagNameNS("*", "br")
        for (i in 0 until brNodes.length) {
            val br = brNodes.item(i) as Element
            if (br.getAttributeNS(W_NS, "type") == "page" || br.getAttribute("w:type") == "page") {
                return DocBlock(type = DocBlockType.PAGE_BREAK)
            }
        }

        val pPr = p.getElementsByTagNameNS("*", "pPr").item(0) as? Element
        val jcVal = (pPr?.getElementsByTagNameNS("*", "jc")?.item(0) as? Element)
            ?.let { it.getAttributeNS(W_NS, "val").ifBlank { it.getAttribute("w:val") } }
        val align = when (jcVal) {
            "center" -> DocAlign.CENTER
            "right" -> DocAlign.RIGHT
            "both" -> DocAlign.JUSTIFY
            else -> DocAlign.LEFT
        }

        val textBuf = StringBuilder()
        var anyBold = false
        var anyItalic = false
        var anyUnderline = false
        var anyStrike = false
        var maxSize = 22

        val runs = p.getElementsByTagNameNS("*", "r")
        for (i in 0 until runs.length) {
            val r = runs.item(i) as Element
            val rPr = r.getElementsByTagNameNS("*", "rPr").item(0) as? Element
            if (rPr != null) {
                if (rPr.getElementsByTagNameNS("*", "b").length > 0) anyBold = true
                if (rPr.getElementsByTagNameNS("*", "i").length > 0) anyItalic = true
                if (rPr.getElementsByTagNameNS("*", "u").length > 0) anyUnderline = true
                if (rPr.getElementsByTagNameNS("*", "strike").length > 0) anyStrike = true
                val szEl = rPr.getElementsByTagNameNS("*", "sz").item(0) as? Element
                val sz = szEl?.let { it.getAttributeNS(W_NS, "val").ifBlank { it.getAttribute("w:val") } }?.toIntOrNull()
                if (sz != null && sz > maxSize) maxSize = sz
            }
            val children = r.childNodes
            for (c in 0 until children.length) {
                val n = children.item(c)
                if (n.nodeType != Node.ELEMENT_NODE) continue
                when (n.localName) {
                    "t" -> textBuf.append(n.textContent)
                    "tab" -> textBuf.append("    ")
                    "br" -> textBuf.append("\n")
                }
            }
        }

        val rawText = textBuf.toString()
        if (rawText.isBlank()) return null

        val type = when {
            rawText.startsWith("•  ") || rawText.startsWith("• ") -> DocBlockType.BULLET
            rawText.startsWith("☑  ") || rawText.startsWith("☐  ") -> DocBlockType.CHECKLIST
            Regex("^\\d+\\.\\s+").containsMatchIn(rawText) -> DocBlockType.NUMBERED
            maxSize >= 40 -> DocBlockType.TITLE
            maxSize >= 32 -> DocBlockType.HEADING1
            maxSize >= 26 -> DocBlockType.HEADING2
            maxSize >= 24 && anyBold -> DocBlockType.HEADING3
            else -> DocBlockType.PARAGRAPH
        }
        val checked = rawText.startsWith("☑")
        val cleaned = when (type) {
            DocBlockType.BULLET -> rawText.removePrefix("•  ").removePrefix("• ")
            DocBlockType.CHECKLIST -> rawText.removePrefix("☑  ").removePrefix("☐  ")
            DocBlockType.NUMBERED -> rawText.replaceFirst(Regex("^\\d+\\.\\s+"), "")
            else -> rawText
        }
        return DocBlock(
            type = type,
            text = cleaned,
            bold = anyBold,
            italic = anyItalic,
            underline = anyUnderline,
            strikethrough = anyStrike,
            checked = checked,
            align = align,
        )
    }

    private fun parseTableElement(tbl: Element): List<List<String>> {
        val out = mutableListOf<List<String>>()
        val trs = tbl.getElementsByTagNameNS("*", "tr")
        for (r in 0 until trs.length) {
            val tr = trs.item(r) as Element
            val row = mutableListOf<String>()
            val tcs = tr.getElementsByTagNameNS("*", "tc")
            for (c in 0 until tcs.length) {
                val tc = tcs.item(c) as Element
                val ts = tc.getElementsByTagNameNS("*", "t")
                val buf = StringBuilder()
                for (t in 0 until ts.length) buf.append(ts.item(t).textContent)
                row.add(buf.toString().trim())
            }
            if (row.isNotEmpty()) out.add(row)
        }
        return out
    }

    private fun putXmlEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
