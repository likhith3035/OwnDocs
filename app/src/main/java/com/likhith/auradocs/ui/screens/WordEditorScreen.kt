package com.likhith.auradocs.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertPageBreak
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.likhith.auradocs.docx.DocAlign
import com.likhith.auradocs.docx.DocBlock
import com.likhith.auradocs.docx.DocBlockType
import com.likhith.auradocs.docx.WordDocument
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import com.likhith.auradocs.R
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.WHATSAPP_GREEN
import com.likhith.auradocs.ui.components.WhatsAppIcon
import com.likhith.auradocs.ui.components.appText
import java.io.File
import java.util.UUID

enum class WordExportFormat(val label: String, val ext: String, val mime: String) {
    DOCX("Word (.docx)", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    PDF("PDF Document", "pdf", "application/pdf"),
    MARKDOWN("Markdown (.md)", "md", "text/markdown"),
    HTML("Web Page (.html)", "html", "text/html"),
    TXT("Plain Text (.txt)", "txt", "text/plain"),
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun WordEditorScreen(
    doc: WordDocument,
    savedSignatures: List<File>,
    onBack: () -> Unit,
    onSaveDoc: (WordDocument) -> Unit,
    onTogglePin: () -> Unit,
    onDeleteDoc: () -> Unit,
    onExport: (WordDocument, WordExportFormat) -> Unit,
    onQuickWhatsApp: (WordDocument) -> Unit,
    onQuickShare: (WordDocument) -> Unit,
    onPrint: (WordDocument) -> Unit,
    onImportImageToDoc: (Uri, (String) -> Unit) -> Unit,
    onInsertSignatureToDoc: (File, (String) -> Unit) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var title by remember(doc.id) { mutableStateOf(doc.title) }
    var headerText by remember(doc.id) { mutableStateOf(doc.headerText) }
    var footerText by remember(doc.id) { mutableStateOf(doc.footerText) }
    var blocks by remember(doc.id) { mutableStateOf(doc.blocks.ifEmpty { listOf(DocBlock()) }) }
    var activeBlockIdx by remember(doc.id) { mutableIntStateOf(0) }
    var paperMode by remember { mutableStateOf(false) }
    var readMode by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showHeaderFooter by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSigPicker by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }

    // Undo / Redo stacks
    val undoStack = remember(doc.id) { mutableStateListOf<List<DocBlock>>() }
    val redoStack = remember(doc.id) { mutableStateListOf<List<DocBlock>>() }

    val currentDoc = remember(doc, title, headerText, footerText, blocks) {
        doc.copy(
            title = title.ifBlank { "Untitled Document" },
            headerText = headerText,
            footerText = footerText,
            blocks = blocks,
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    // Debounced auto-save prevents disk thrashing during fast typing or rapid screen switches
    LaunchedEffect(title, headerText, footerText, blocks) {
        kotlinx.coroutines.delay(450L)
        onSaveDoc(currentDoc)
    }

    fun commitBlocks(next: List<DocBlock>, recordUndo: Boolean = true) {
        if (recordUndo) {
            undoStack.add(blocks)
            if (undoStack.size > 30) undoStack.removeAt(0)
            redoStack.clear()
        }
        blocks = next.ifEmpty { listOf(DocBlock()) }
        activeBlockIdx = activeBlockIdx.coerceIn(0, blocks.lastIndex)
    }

    fun updateActiveBlock(transform: (DocBlock) -> DocBlock) {
        val idx = activeBlockIdx.coerceIn(0, blocks.lastIndex)
        val next = blocks.toMutableList()
        next[idx] = transform(next[idx])
        commitBlocks(next, recordUndo = true)
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onImportImageToDoc(uri) { savedPath ->
                val insertAt = (activeBlockIdx + 1).coerceAtMost(blocks.size)
                val next = blocks.toMutableList().apply {
                    add(insertAt, DocBlock(type = DocBlockType.IMAGE, imagePath = savedPath))
                    add(insertAt + 1, DocBlock(type = DocBlockType.PARAGRAPH, text = ""))
                }
                commitBlocks(next)
                activeBlockIdx = insertAt + 1
            }
        }
    }

    val pageBg = if (paperMode) Color(0xFFFDFDFB) else scheme.background
    val pageTextColor = if (paperMode) Color(0xFF111827) else scheme.onBackground
    val hintColor = if (paperMode) Color(0xFF9CA3AF) else scheme.onSurfaceVariant.copy(alpha = 0.65f)
    val activeBlock = blocks.getOrNull(activeBlockIdx.coerceIn(0, blocks.lastIndex))

    if (showRename) {
        var draft by remember { mutableStateOf(title) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename Document") },
            text = { OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { title = draft.trim().ifBlank { "Untitled Document" }; showRename = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } },
        )
    }

    if (showHeaderFooter) {
        var hDraft by remember { mutableStateOf(headerText) }
        var fDraft by remember { mutableStateOf(footerText) }
        AlertDialog(
            onDismissRequest = { showHeaderFooter = false },
            title = { Text("Header & Footer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Printed on every exported Word (.docx) & PDF page.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = hDraft, onValueChange = { hDraft = it }, label = { Text("Running Header") }, singleLine = true)
                    OutlinedTextField(value = fDraft, onValueChange = { fDraft = it }, label = { Text("Running Footer") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    headerText = hDraft.trim()
                    footerText = fDraft.trim()
                    showHeaderFooter = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showHeaderFooter = false }) { Text("Cancel") } },
        )
    }

    if (showStats) {
        AlertDialog(
            onDismissRequest = { showStats = false },
            title = { Text("Document Stats", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Words: ${currentDoc.wordCount()}")
                    Text("Characters: ${currentDoc.charCount()}")
                    Text("Blocks: ${currentDoc.blocks.size}")
                    Text("Estimated A4 pages: ${currentDoc.estimatedPages()}")
                    Text("Reading time: ~${currentDoc.readingTimeMinutes()} min")
                }
            },
            confirmButton = { TextButton(onClick = { showStats = false }) { Text("Close") } },
        )
    }

    if (showFindReplace) {
        AlertDialog(
            onDismissRequest = { showFindReplace = false },
            title = { Text("Find & Replace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = findQuery, onValueChange = { findQuery = it }, label = { Text("Find") }, singleLine = true)
                    OutlinedTextField(value = replaceQuery, onValueChange = { replaceQuery = it }, label = { Text("Replace with") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (findQuery.isNotEmpty()) {
                        val next = blocks.map { b ->
                            if (b.type == DocBlockType.TABLE) {
                                b.copy(tableRows = b.tableRows.map { r -> r.map { it.replace(findQuery, replaceQuery, ignoreCase = true) } })
                            } else {
                                b.copy(text = b.text.replace(findQuery, replaceQuery, ignoreCase = true))
                            }
                        }
                        commitBlocks(next)
                    }
                    showFindReplace = false
                }) { Text("Replace All") }
            },
            dismissButton = { TextButton(onClick = { showFindReplace = false }) { Text("Cancel") } },
        )
    }

    if (showSigPicker) {
        AlertDialog(
            onDismissRequest = { showSigPicker = false },
            title = { Text("Insert Saved Signature") },
            text = {
                if (savedSignatures.isEmpty()) {
                    Text("No saved signatures yet — draw or extract one inside Toolkit.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedSignatures.forEach { file ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showSigPicker = false
                                        onInsertSignatureToDoc(file) { savedPath ->
                                            val insertAt = (activeBlockIdx + 1).coerceAtMost(blocks.size)
                                            val next = blocks.toMutableList().apply {
                                                add(insertAt, DocBlock(type = DocBlockType.IMAGE, imagePath = savedPath))
                                                add(insertAt + 1, DocBlock(type = DocBlockType.PARAGRAPH, text = ""))
                                            }
                                            commitBlocks(next)
                                            activeBlockIdx = insertAt + 1
                                        }
                                    },
                            ) {
                                AsyncImage(
                                    model = file,
                                    contentDescription = "Signature",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(6.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSigPicker = false }) { Text("Close") } },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Document?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${currentDoc.title}\" permanently from your offline vault?") },
            confirmButton = {
                Button(shape = RoundedCornerShape(50), onClick = { showDeleteConfirm = false; onDeleteDoc() }) {
                    Text("Yes, Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("No, Keep") } },
        )
    }

    if (showExportSheet) {
        ModalBottomSheet(onDismissRequest = { showExportSheet = false }, containerColor = scheme.surface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Export Document", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                Text("Save real Word (.docx), print-ready A4 PDF, Markdown, HTML, or Plain Text.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                WordExportFormat.entries.forEach { fmt ->
                    val isPrimary = fmt == WordExportFormat.DOCX || fmt == WordExportFormat.PDF
                    if (isPrimary) {
                        Button(
                            onClick = { showExportSheet = false; onExport(currentDoc, fmt) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export as ${fmt.label}", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showExportSheet = false; onExport(currentDoc, fmt) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        ) { Text("Export as ${fmt.label}") }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(pageBg).imePadding()) {
        // Sleek distraction-free top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(scheme.surfaceContainerLow)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f).clickable { showRename = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = scheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "${currentDoc.wordCount()} words · ~${currentDoc.estimatedPages()}p",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(OFFLINE_DOT_GREEN))
                    Text(
                        text = appText(R.string.status_saved),
                        style = MaterialTheme.typography.labelSmall,
                        color = OFFLINE_DOT_GREEN,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            IconButton(onClick = { onQuickWhatsApp(currentDoc) }) {
                WhatsAppIcon(size = 20.dp, tint = WHATSAPP_GREEN)
            }
            IconButton(onClick = { onQuickShare(currentDoc) }) {
                Icon(Icons.Rounded.Share, contentDescription = "Share PDF", tint = scheme.onBackground)
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = scheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(if (readMode) "Switch to Edit Mode" else "Read Mode") },
                        leadingIcon = { Icon(if (readMode) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                        onClick = { showMenu = false; readMode = !readMode },
                    )
                    DropdownMenuItem(
                        text = { Text(if (paperMode) "OLED Dark Paper" else "White Print Paper") },
                        leadingIcon = { Icon(Icons.Rounded.WbSunny, contentDescription = null) },
                        onClick = { showMenu = false; paperMode = !paperMode },
                    )
                    DropdownMenuItem(
                        text = { Text("Find & Replace") },
                        leadingIcon = { Icon(Icons.Rounded.FindReplace, contentDescription = null) },
                        onClick = { showMenu = false; showFindReplace = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Header & Footer") },
                        leadingIcon = { Icon(Icons.Rounded.HorizontalRule, contentDescription = null) },
                        onClick = { showMenu = false; showHeaderFooter = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Word Count & Stats") },
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        onClick = { showMenu = false; showStats = true },
                    )
                    DropdownMenuItem(
                        text = { Text(if (doc.pinned) "Unpin from Top" else "Pin to Top") },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                        onClick = { showMenu = false; onTogglePin() },
                    )
                    DropdownMenuItem(
                        text = { Text("Export As...") },
                        leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                        onClick = { showMenu = false; showExportSheet = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Print PDF") },
                        leadingIcon = { Icon(Icons.Rounded.Print, contentDescription = null) },
                        onClick = { showMenu = false; onPrint(currentDoc) },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Document") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = { showMenu = false; showDeleteConfirm = true },
                    )
                }
            }
        }

        // Document canvas (clean, spacious, zero clutter)
        var numberedRank = 0
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(blocks, key = { _, b -> b.id }) { idx, block ->
                if (block.type == DocBlockType.NUMBERED) numberedRank++ else numberedRank = 0
                val displayNumber = if (block.type == DocBlockType.NUMBERED) numberedRank else 0
                val isSelected = !readMode && idx == activeBlockIdx

                WordBlockRow(
                    block = block,
                    indexNumber = displayNumber,
                    selected = isSelected,
                    readMode = readMode,
                    textColor = pageTextColor,
                    hintColor = hintColor,
                    paperMode = paperMode,
                    onFocus = { activeBlockIdx = idx },
                    onTextChange = { newText ->
                        val next = blocks.toMutableList()
                        next[idx] = next[idx].copy(text = newText)
                        blocks = next
                    },
                    onToggleCheck = {
                        val next = blocks.toMutableList()
                        next[idx] = next[idx].copy(checked = !next[idx].checked)
                        commitBlocks(next)
                    },
                    onTableChange = { rows ->
                        val next = blocks.toMutableList()
                        next[idx] = next[idx].copy(tableRows = rows)
                        blocks = next
                    },
                    onDeleteBlock = {
                        if (blocks.size > 1) {
                            val next = blocks.toMutableList().apply { removeAt(idx) }
                            commitBlocks(next)
                        }
                    },
                )
            }

            if (!readMode) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            shape = RoundedCornerShape(50),
                            onClick = {
                                val next = blocks + DocBlock(type = DocBlockType.PARAGRAPH, text = "")
                                commitBlocks(next)
                                activeBlockIdx = next.lastIndex
                            },
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Paragraph")
                        }
                        OutlinedButton(
                            shape = RoundedCornerShape(50),
                            onClick = {
                                val next = blocks + DocBlock(
                                    type = DocBlockType.TABLE,
                                    tableRows = listOf(listOf("Header 1", "Header 2"), listOf("", "")),
                                )
                                commitBlocks(next)
                                activeBlockIdx = next.lastIndex
                            },
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Table")
                        }
                    }
                }
            }
        }

        // One-hand floating formatting pill bar (hidden cleanly in Read Mode)
        if (!readMode && activeBlock != null) {
            Surface(
                color = scheme.surfaceContainerLow,
                border = BorderStroke(0.85.dp, scheme.outline.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Row 1: Block type switcher pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            DocBlockType.PARAGRAPH,
                            DocBlockType.TITLE,
                            DocBlockType.HEADING1,
                            DocBlockType.HEADING2,
                            DocBlockType.HEADING3,
                            DocBlockType.BULLET,
                            DocBlockType.NUMBERED,
                            DocBlockType.CHECKLIST,
                        ).forEach { type ->
                            AuraModePill(
                                label = type.shortLabel,
                                selected = activeBlock.type == type,
                                onClick = { updateActiveBlock { it.copy(type = type) } },
                            )
                        }
                    }
                    // Row 2: Styles, Align, Insert, Undo/Redo, Export
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { updateActiveBlock { it.copy(bold = !it.bold) } }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", tint = if (activeBlock.bold) scheme.onBackground else scheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { updateActiveBlock { it.copy(italic = !it.italic) } }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", tint = if (activeBlock.italic) scheme.onBackground else scheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { updateActiveBlock { it.copy(underline = !it.underline) } }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.FormatUnderlined, contentDescription = "Underline", tint = if (activeBlock.underline) scheme.onBackground else scheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { updateActiveBlock { it.copy(strikethrough = !it.strikethrough) } }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.FormatStrikethrough, contentDescription = "Strike", tint = if (activeBlock.strikethrough) scheme.onBackground else scheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = {
                                val nextAlign = when (activeBlock.align) {
                                    DocAlign.LEFT -> DocAlign.CENTER
                                    DocAlign.CENTER -> DocAlign.RIGHT
                                    DocAlign.RIGHT -> DocAlign.LEFT
                                    DocAlign.JUSTIFY -> DocAlign.LEFT
                                }
                                updateActiveBlock { it.copy(align = nextAlign) }
                            },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                when (activeBlock.align) {
                                    DocAlign.CENTER -> Icons.Rounded.FormatAlignCenter
                                    DocAlign.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
                                    else -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                                },
                                contentDescription = "Align",
                                tint = scheme.onBackground,
                            )
                        }
                        IconButton(
                            onClick = {
                                val at = (activeBlockIdx + 1).coerceAtMost(blocks.size)
                                commitBlocks(blocks.toMutableList().apply { add(at, DocBlock(type = DocBlockType.DIVIDER)) })
                            },
                            modifier = Modifier.size(38.dp),
                        ) { Icon(Icons.Rounded.HorizontalRule, contentDescription = "Divider", tint = scheme.onSurfaceVariant) }
                        IconButton(
                            onClick = {
                                val at = (activeBlockIdx + 1).coerceAtMost(blocks.size)
                                commitBlocks(blocks.toMutableList().apply { add(at, DocBlock(type = DocBlockType.PAGE_BREAK)) })
                            },
                            modifier = Modifier.size(38.dp),
                        ) { Icon(Icons.Rounded.InsertPageBreak, contentDescription = "Page Break", tint = scheme.onSurfaceVariant) }
                        IconButton(
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.size(38.dp),
                        ) { Icon(Icons.Rounded.Image, contentDescription = "Insert Image", tint = scheme.onSurfaceVariant) }
                        IconButton(
                            onClick = { showSigPicker = true },
                            modifier = Modifier.size(38.dp),
                        ) { Icon(Icons.Rounded.Draw, contentDescription = "Insert Signature", tint = scheme.onSurfaceVariant) }
                        IconButton(
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(blocks)
                                    blocks = undoStack.removeAt(undoStack.lastIndex)
                                }
                            },
                            enabled = undoStack.isNotEmpty(),
                            modifier = Modifier.size(38.dp),
                        ) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo") }
                        IconButton(
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(blocks)
                                    blocks = redoStack.removeAt(redoStack.lastIndex)
                                }
                            },
                            enabled = redoStack.isNotEmpty(),
                            modifier = Modifier.size(38.dp),
                        ) { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo") }
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = { showExportSheet = true },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.heightIn(min = 38.dp),
                        ) {
                            Text("Export", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (readMode) {
            Surface(
                color = scheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Button(onClick = { readMode = false }, shape = RoundedCornerShape(50)) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back to Edit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WordBlockRow(
    block: DocBlock,
    indexNumber: Int,
    selected: Boolean,
    readMode: Boolean,
    textColor: Color,
    hintColor: Color,
    paperMode: Boolean,
    onFocus: () -> Unit,
    onTextChange: (String) -> Unit,
    onToggleCheck: () -> Unit,
    onTableChange: (List<List<String>>) -> Unit,
    onDeleteBlock: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val borderColor = if (selected) scheme.outline.copy(alpha = 0.55f) else Color.Transparent

    when (block.type) {
        DocBlockType.DIVIDER -> {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onFocus() }.padding(vertical = 8.dp)) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = if (paperMode) Color(0xFFCBD5E1) else scheme.outline)
                if (selected) {
                    IconButton(onClick = onDeleteBlock, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete divider", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        DocBlockType.PAGE_BREAK -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (paperMode) Color(0xFFF1F5F9) else scheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().clickable { onFocus() }.padding(vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("— Page Break —", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    if (selected) {
                        IconButton(onClick = onDeleteBlock, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
        DocBlockType.IMAGE -> {
            val path = block.imagePath
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(if (selected) 1.5.dp else 0.8.dp, if (selected) scheme.onSurface else scheme.outline.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .clickable { onFocus() }
                    .padding(6.dp),
            ) {
                if (path != null && File(path).exists()) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Inserted image",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 260.dp),
                    )
                }
                if (selected) {
                    IconButton(onClick = onDeleteBlock, modifier = Modifier.align(Alignment.TopEnd).size(30.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete image", tint = Color.Black)
                    }
                }
            }
        }
        DocBlockType.TABLE -> {
            val rows = block.tableRows.ifEmpty { listOf(listOf("Col 1", "Col 2"), listOf("", "")) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(0.8.dp, scheme.outline.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .clickable { onFocus() },
            ) {
                rows.forEachIndexed { rIdx, row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        row.forEachIndexed { cIdx, cell ->
                            BasicTextField(
                                value = cell,
                                onValueChange = { txt ->
                                    val updated = rows.mapIndexed { ri, r ->
                                        if (ri != rIdx) r else r.mapIndexed { ci, c -> if (ci == cIdx) txt else c }
                                    }
                                    onTableChange(updated)
                                },
                                enabled = !readMode,
                                textStyle = TextStyle(
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal,
                                ),
                                cursorBrush = SolidColor(textColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        when {
                                            rIdx == 0 && paperMode -> Color(0xFFF1F5F9)
                                            rIdx == 0 -> scheme.surfaceContainerHigh
                                            else -> Color.Transparent
                                        },
                                    )
                                    .border(0.5.dp, scheme.outline.copy(alpha = 0.35f))
                                    .padding(8.dp)
                                    .onFocusChanged { if (it.isFocused) onFocus() },
                            )
                        }
                    }
                }
                if (!readMode && selected) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TextButton(onClick = {
                            val cols = rows.firstOrNull()?.size ?: 2
                            onTableChange(rows + listOf(List(cols) { "" }))
                        }) { Text("+ Row", fontSize = 11.sp) }
                        TextButton(onClick = {
                            onTableChange(rows.map { it + "" })
                        }) { Text("+ Col", fontSize = 11.sp) }
                        TextButton(onClick = {
                            if (rows.size > 1) onTableChange(rows.dropLast(1))
                        }) { Text("- Row", fontSize = 11.sp) }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onDeleteBlock, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete table", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        else -> {
            val (fontSize, defaultBold) = when (block.type) {
                DocBlockType.TITLE -> 24.sp to true
                DocBlockType.HEADING1 -> 20.sp to true
                DocBlockType.HEADING2 -> 17.sp to true
                DocBlockType.HEADING3 -> 15.sp to true
                else -> 14.5.sp to false
            }
            val align = when (block.align) {
                DocAlign.CENTER -> TextAlign.Center
                DocAlign.RIGHT -> TextAlign.End
                DocAlign.JUSTIFY -> TextAlign.Justify
                DocAlign.LEFT -> TextAlign.Start
            }
            val deco = when {
                block.underline && block.strikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                block.underline -> TextDecoration.Underline
                block.strikethrough -> TextDecoration.LineThrough
                else -> TextDecoration.None
            }
            val placeholder = when (block.type) {
                DocBlockType.TITLE -> "Document title"
                DocBlockType.HEADING1, DocBlockType.HEADING2, DocBlockType.HEADING3 -> "Section heading"
                else -> "Start writing..."
            }
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(if (selected) 0.7.dp else 0.dp, borderColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                when (block.type) {
                    DocBlockType.BULLET -> Text("•", fontSize = 16.sp, color = textColor, modifier = Modifier.padding(end = 8.dp, top = 1.dp))
                    DocBlockType.NUMBERED -> Text("$indexNumber.", fontSize = 14.sp, color = textColor, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 6.dp, top = 1.dp))
                    DocBlockType.CHECKLIST -> Icon(
                        imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = "Toggle task",
                        tint = textColor,
                        modifier = Modifier
                            .padding(end = 6.dp, top = 1.dp)
                            .size(18.dp)
                            .clickable { onToggleCheck() },
                    )
                    else -> Unit
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (block.text.isEmpty() && !readMode) {
                        Text(placeholder, fontSize = fontSize, color = hintColor, textAlign = align, modifier = Modifier.fillMaxWidth())
                    }
                    BasicTextField(
                        value = block.text,
                        onValueChange = onTextChange,
                        enabled = !readMode,
                        cursorBrush = SolidColor(textColor),
                        visualTransformation = remember(textColor, hintColor) {
                            InlineMarkupVisualTransformation(markerColor = hintColor.copy(alpha = 0.45f))
                        },
                        textStyle = TextStyle(
                            color = textColor,
                            fontSize = fontSize,
                            fontWeight = if (block.bold || defaultBold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (block.italic) FontStyle.Italic else FontStyle.Normal,
                            textDecoration = deco,
                            textAlign = align,
                            lineHeight = (fontSize.value * 1.42f).sp,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { if (it.isFocused) onFocus() },
                    )
                }
            }
        }
    }
}

/**
 * Live WYSIWYG inline formatter for **bold**, *italic*, __underline__, and ~~strike~~.
 * Keeps character offsets 1:1 via [OffsetMapping.Identity] so cursor editing never jumps,
 * while softening the raw marker characters visually as you type.
 */
private class InlineMarkupVisualTransformation(
    private val markerColor: Color,
) : VisualTransformation {
    private val tokenRegex = Regex("(\\*\\*[^*]+\\*\\*)|(__[^_]+__)|(~~[^~]+~~)|(\\*[^*]+\\*)")

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val builder = AnnotatedString.Builder(raw)
        val dimStyle = SpanStyle(color = markerColor, fontSize = 10.sp)

        for (match in tokenRegex.findAll(raw)) {
            val tok = match.value
            val start = match.range.first
            val end = match.range.last + 1
            when {
                tok.startsWith("**") && tok.endsWith("**") && tok.length > 4 -> {
                    builder.addStyle(dimStyle, start, start + 2)
                    builder.addStyle(SpanStyle(fontWeight = FontWeight.Bold), start + 2, end - 2)
                    builder.addStyle(dimStyle, end - 2, end)
                }
                tok.startsWith("__") && tok.endsWith("__") && tok.length > 4 -> {
                    builder.addStyle(dimStyle, start, start + 2)
                    builder.addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start + 2, end - 2)
                    builder.addStyle(dimStyle, end - 2, end)
                }
                tok.startsWith("~~") && tok.endsWith("~~") && tok.length > 4 -> {
                    builder.addStyle(dimStyle, start, start + 2)
                    builder.addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start + 2, end - 2)
                    builder.addStyle(dimStyle, end - 2, end)
                }
                tok.startsWith("*") && tok.endsWith("*") && tok.length > 2 -> {
                    builder.addStyle(dimStyle, start, start + 1)
                    builder.addStyle(SpanStyle(fontStyle = FontStyle.Italic), start + 1, end - 1)
                    builder.addStyle(dimStyle, end - 1, end)
                }
            }
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
