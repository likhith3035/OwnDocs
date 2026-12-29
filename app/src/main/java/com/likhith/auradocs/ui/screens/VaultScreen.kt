package com.likhith.auradocs.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.data.VaultRepository
import com.likhith.auradocs.docx.WordDocument
import com.likhith.auradocs.ui.AuraDocsUiState
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.AuraQuickActionChip
import com.likhith.auradocs.ui.components.AuraStatBadge
import com.likhith.auradocs.ui.components.FileGlyphKind
import com.likhith.auradocs.ui.components.MiniFileGlyph
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import com.likhith.auradocs.ui.components.PrivacyOfflinePill
import com.likhith.auradocs.ui.components.VoiceSearchIconButton
import com.likhith.auradocs.ui.components.WHATSAPP_GREEN
import com.likhith.auradocs.ui.components.WhatsAppIcon
import com.likhith.auradocs.ui.components.appText
import com.likhith.auradocs.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultScreen(
    state: AuraDocsUiState,
    onScanModeChange: (DocMode) -> Unit,
    onVaultFilterChange: (DocMode?) -> Unit,
    onFolderChange: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleGridMode: () -> Unit,
    onStartSmartScan: (DocMode) -> Unit,
    onImportGallery: (DocMode) -> Unit,
    onOpenTools: () -> Unit,
    onOpenWhatsAppDirect: () -> Unit,
    onOpenNewWordDoc: () -> Unit,
    onOpenCompressionLab: () -> Unit,
    onOpenConvertHub: () -> Unit,
    onOpenWordDocument: (WordDocument) -> Unit,
    onDeleteWordDocument: (WordDocument) -> Unit,
    onOpenDocument: (AuraDocument) -> Unit,
    onDeleteDocument: (AuraDocument) -> Unit,
    onBatchMerge: (Set<String>) -> Unit = {},
    onBatchZip: (Set<String>) -> Unit = {},
    onBatchDelete: (Set<String>) -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val docs = state.filteredDocuments
    var pendingDelete by remember { mutableStateOf<AuraDocument?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingBatchDelete by remember { mutableStateOf(false) }

    if (pendingBatchDelete && selectedIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { pendingBatchDelete = false },
            title = { Text("Delete ${selectedIds.size} Document(s)?", fontWeight = FontWeight.Bold) },
            text = { Text("The selected scans will be permanently removed from your vault.") },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(50),
                    onClick = {
                        val toDel = selectedIds
                        selectedIds = emptySet()
                        pendingBatchDelete = false
                        onBatchDelete(toDel)
                    },
                ) { Text("Delete All") }
            },
            dismissButton = { TextButton(onClick = { pendingBatchDelete = false }) { Text("Cancel") } },
        )
    }

    pendingDelete?.let { docToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Document?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"${docToDelete.title}\" and its local scanned pages will be permanently removed from your vault.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(50),
                    onClick = {
                        pendingDelete = null
                        onDeleteDocument(docToDelete)
                    },
                ) { Text("Yes, Delete", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("No, Keep") }
            },
        )
    }

    val totalPages = remember(state.documents) { state.documents.sumOf { it.pages.size } }
    val lockedCount = remember(state.documents) { state.documents.count { it.locked } }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 18.dp, bottom = if (selectedIds.isNotEmpty()) 140.dp else 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OwnDocs",
                        style = MaterialTheme.typography.displaySmall,
                        color = scheme.onBackground,
                    )
                    PrivacyOfflinePill()
                }
                if (state.documents.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainer,
                        border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.34f)),
                    ) {
                        IconButton(onClick = onToggleGridMode) {
                            Icon(
                                imageVector = if (state.vaultGridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (state.vaultGridMode) "Switch to list view" else "Switch to grid view",
                                tint = scheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Compact Vault Stats Strip
        if (state.documents.isNotEmpty() || state.wordDocuments.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AuraStatBadge(value = "${state.documents.size}", label = if (state.documents.size == 1) "Scan" else "Scans")
                    if (state.wordDocuments.isNotEmpty()) {
                        AuraStatBadge(value = "${state.wordDocuments.size}", label = "Word")
                    }
                    AuraStatBadge(value = "$totalPages", label = if (totalPages == 1) "Page" else "Pages")
                    if (lockedCount > 0) {
                        AuraStatBadge(value = "$lockedCount", label = "Locked")
                    }
                    AuraStatBadge(value = "0 KB", label = "Cloud")
                }
            }
        }

        // Editorial Viewfinder Hero Scan Card
        item {
            AuraHairlineCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ViewfinderReticleIcon(modifier = Modifier.size(44.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Studio Scan & Convert",
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "Auto-straighten, enhance, mask IDs, or compress to exact KB.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DocMode.entries.forEach { mode ->
                            AuraModePill(
                                label = mode.shortLabel,
                                selected = state.scanMode == mode,
                                onClick = { onScanModeChange(mode) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onStartSmartScan(state.scanMode) },
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            shape = RoundedCornerShape(50),
                        ) {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Smart Scan", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onImportGallery(state.scanMode) },
                            modifier = Modifier.weight(0.75f).heightIn(min = 46.dp),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.42f)),
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Import", maxLines = 1)
                        }
                    }
                }
            }
        }

        // One-tap Studio Quick Actions Strip (incl. WhatsApp Direct without saving number!)
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceContainer,
                    border = BorderStroke(0.8.dp, WHATSAPP_GREEN.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenWhatsAppDirect),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        WhatsAppIcon(size = 15.dp, tint = WHATSAPP_GREEN)
                        Text(
                            text = "WhatsApp Direct",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                AuraQuickActionChip(Icons.Rounded.Description, "Word Doc", onClick = onOpenNewWordDoc)
                AuraQuickActionChip(Icons.Rounded.Compress, "Compress", onClick = onOpenCompressionLab)
                AuraQuickActionChip(Icons.Rounded.Badge, "ID Card A4", onClick = { onStartSmartScan(DocMode.ID_CARD) })
                AuraQuickActionChip(Icons.Rounded.GridView, "Convert Hub", onClick = onOpenConvertHub)
                AuraQuickActionChip(Icons.Rounded.Collections, "PDF Tools", onClick = onOpenTools)
            }
        }

        if (state.documents.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search titles, typos, OCR text…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VoiceSearchIconButton(
                                languageTag = state.appLanguage,
                                onResult = { onSearchChange(it) },
                            )
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.availableFolders.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AuraModePill(
                            label = "All Folders",
                            selected = state.activeFolder == null,
                            onClick = { onFolderChange(null) },
                        )
                        state.availableFolders.forEach { folder ->
                            AuraModePill(
                                label = folder,
                                selected = state.activeFolder == folder,
                                onClick = { onFolderChange(folder) },
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AuraModePill(
                        label = "All (${state.documents.size})",
                        selected = state.vaultFilter == null,
                        onClick = { onVaultFilterChange(null) },
                    )
                    DocMode.entries.forEach { mode ->
                        val count = state.documents.count { it.mode == mode }
                        if (count > 0) {
                            AuraModePill(
                                label = "${mode.shortLabel} ($count)",
                                selected = state.vaultFilter == mode,
                                onClick = { onVaultFilterChange(mode) },
                            )
                        }
                    }
                }
            }
        }

        // Editable Word (.docx) documents section
        val wordDocs = state.filteredWordDocuments
        if (wordDocs.isNotEmpty()) {
            item {
                Text("${appText(R.string.vault_word_docs)} (${wordDocs.size})", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
            items(wordDocs, key = { "word-${it.id}" }) { wDoc ->
                AuraHairlineCard(onClick = { onOpenWordDocument(wDoc) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            MiniFileGlyph(kind = FileGlyphKind.DOCX, size = 44.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(wDoc.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (wDoc.pinned) Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", modifier = Modifier.size(12.dp))
                                Text(
                                    text = "DOCX · ${wDoc.wordCount()} words · ~${wDoc.estimatedPages()}p",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteWordDocument(wDoc) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (docs.isEmpty() && wordDocs.isEmpty()) {
            item {
                VaultEmptyState(isVaultTrulyEmpty = state.documents.isEmpty())
            }
        } else if (state.vaultGridMode) {
            val rows = docs.chunked(2)
            items(rows, key = { pair -> pair.joinToString("-") { it.id } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { doc ->
                        val isSelected = doc.id in selectedIds
                        DocumentVaultGridCard(
                            doc = doc,
                            selected = isSelected,
                            selectionMode = selectedIds.isNotEmpty(),
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    selectedIds = if (isSelected) selectedIds - doc.id else selectedIds + doc.id
                                } else {
                                    onOpenDocument(doc)
                                }
                            },
                            onLongClick = {
                                selectedIds = if (isSelected) selectedIds - doc.id else selectedIds + doc.id
                            },
                            onDelete = { pendingDelete = doc },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(docs, key = { it.id }) { doc ->
                val isSelected = doc.id in selectedIds
                DocumentVaultRow(
                    doc = doc,
                    selected = isSelected,
                    onClick = {
                        if (selectedIds.isNotEmpty()) {
                            selectedIds = if (isSelected) selectedIds - doc.id else selectedIds + doc.id
                        } else {
                            onOpenDocument(doc)
                        }
                    },
                    onLongClick = {
                        selectedIds = if (isSelected) selectedIds - doc.id else selectedIds + doc.id
                    },
                    onDelete = { pendingDelete = doc },
                )
            }
        }
    }

    if (selectedIds.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, OFFLINE_DOT_GREEN.copy(alpha = 0.65f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = PAGE_GUTTER, vertical = 92.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = { selectedIds = emptySet() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(18.dp))
                }
                Text(
                    "${selectedIds.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = OFFLINE_DOT_GREEN,
                )
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        onBatchMerge(ids)
                    },
                    enabled = selectedIds.size >= 2,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Rounded.Merge, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(appText(R.string.vault_merge), maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        onBatchZip(ids)
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ZIP", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(
                    onClick = { pendingBatchDelete = true },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    }
}

/** Crisp minimalist corner-bracket viewfinder badge (drawn in pure Canvas). */
@Composable
private fun ViewfinderReticleIcon(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(scheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val c = scheme.onSurface
            val stroke = 2.2.dp.toPx()
            val len = size.width * 0.28f
            val w = size.width
            val h = size.height
            // Top-left
            drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
            drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
            // Top-right
            drawLine(c, Offset(w - len, 0f), Offset(w, 0f), stroke, StrokeCap.Round)
            drawLine(c, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
            // Bottom-left
            drawLine(c, Offset(0f, h - len), Offset(0f, h), stroke, StrokeCap.Round)
            drawLine(c, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
            // Bottom-right
            drawLine(c, Offset(w - len, h), Offset(w, h), stroke, StrokeCap.Round)
            drawLine(c, Offset(w, h - len), Offset(w, h), stroke, StrokeCap.Round)
            // Subtle center scan line
            drawLine(
                c.copy(alpha = 0.5f),
                Offset(w * 0.2f, h * 0.5f),
                Offset(w * 0.8f, h * 0.5f),
                1.4.dp.toPx(),
                StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun VaultEmptyState(isVaultTrulyEmpty: Boolean) {
    val scheme = MaterialTheme.colorScheme
    AuraHairlineCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (isVaultTrulyEmpty) "Your private vault is ready" else "No matching documents",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                Text(
                    text = if (isVaultTrulyEmpty) {
                        "Every original photo stays inside your phone — zero cloud uploads."
                    } else {
                        "Try clearing your search or switching folder filters."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            if (isVaultTrulyEmpty) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EmptyStepTile("1", Icons.Rounded.DocumentScanner, "Snap", Modifier.weight(1f))
                    EmptyStepTile("2", Icons.Rounded.AutoFixHigh, "Straighten", Modifier.weight(1f))
                    EmptyStepTile("3", Icons.Rounded.Compress, "Export ≤ KB", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun EmptyStepTile(
    step: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = scheme.surfaceContainerHigh,
        border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.24f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(16.dp))
            }
            Text(
                text = "$step. $label",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentVaultGridCard(
    doc: AuraDocument,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val thumbPath = doc.pages.firstOrNull()?.processedPath
    val hasStack = doc.pages.size > 1
    val hasOcr = doc.pages.any { it.ocrText.isNotBlank() }
    val expiryDays = doc.daysUntilExpiry()
    val icon = when (doc.mode) {
        DocMode.ID_CARD -> Icons.Rounded.Badge
        DocMode.MULTI_PAGE -> Icons.Rounded.Collections
        else -> Icons.Rounded.Description
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(
            if (selected) 2.dp else 0.85.dp,
            if (selected) OFFLINE_DOT_GREEN else scheme.outline.copy(alpha = 0.34f),
        ),
    ) {
        Box {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f),
            ) {
                if (hasStack) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 6.dp, bottom = 6.dp)
                            .offset(x = 2.dp, y = (-2).dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.surfaceContainerHighest)
                            .border(0.7.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = if (hasStack) 6.dp else 0.dp, top = if (hasStack) 6.dp else 0.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(scheme.surfaceContainerHigh)
                        .border(0.7.dp, scheme.outline.copy(alpha = 0.24f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumbPath != null && File(thumbPath).exists()) {
                        AsyncImage(
                            model = File(thumbPath),
                            contentDescription = doc.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
                    }

                    if (hasOcr) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scheme.background.copy(alpha = 0.86f),
                            border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                        ) {
                            Text(
                                text = "OCR",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onBackground,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (expiryDays != null && expiryDays <= 60) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (expiryDays <= 0) androidx.compose.ui.graphics.Color(0xFFDC2626) else scheme.background.copy(alpha = 0.88f),
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                        ) {
                            Text(
                                text = if (expiryDays <= 0) "EXPIRED" else "${expiryDays}d",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (expiryDays <= 0) androidx.compose.ui.graphics.Color.White else scheme.onBackground,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (doc.pinned) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.background.copy(alpha = 0.88f),
                            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                        ) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = scheme.onBackground,
                                modifier = Modifier.padding(4.dp).size(11.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scheme.background.copy(alpha = 0.86f),
                        border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            if (doc.locked) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = scheme.onBackground, modifier = Modifier.size(10.dp))
                            }
                            Text(
                                text = "${doc.pages.size}p",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onBackground,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = doc.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(if (doc.folder.isNotBlank()) doc.folder else doc.mode.shortLabel)
                            doc.lastExportedSizeBytes?.let { append(" · ${VaultRepository.formatBytes(it)}") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) OFFLINE_DOT_GREEN else Color.Black.copy(alpha = 0.48f))
                    .border(1.2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF052E16), modifier = Modifier.size(14.dp))
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentVaultRow(
    doc: AuraDocument,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val thumbPath = doc.pages.firstOrNull()?.processedPath
    val dateText = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(doc.updatedAtMs))
    val hasOcr = doc.pages.any { it.ocrText.isNotBlank() }
    val expiryDays = doc.daysUntilExpiry()
    val icon = when (doc.mode) {
        DocMode.ID_CARD -> Icons.Rounded.Badge
        DocMode.MULTI_PAGE -> Icons.Rounded.Collections
        else -> Icons.Rounded.Description
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(
            if (selected) 2.dp else 0.85.dp,
            if (selected) OFFLINE_DOT_GREEN else scheme.outline.copy(alpha = 0.34f),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbPath != null && File(thumbPath).exists()) {
                    AsyncImage(
                        model = File(thumbPath),
                        contentDescription = doc.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (doc.pinned) {
                        Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = scheme.onSurface, modifier = Modifier.size(13.dp))
                    }
                    if (doc.locked) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = scheme.onSurface, modifier = Modifier.size(13.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = scheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = if (doc.folder.isNotBlank()) doc.folder else doc.mode.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (doc.pages.any { it.ocrText.isNotBlank() }) {
                        Surface(shape = RoundedCornerShape(6.dp), color = scheme.surfaceContainerHighest) {
                            Text(
                                text = "OCR",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                    val rowExpDays = doc.daysUntilExpiry()
                    if (rowExpDays != null && rowExpDays <= 60) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (rowExpDays <= 0) androidx.compose.ui.graphics.Color(0xFFDC2626) else scheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = if (rowExpDays <= 0) "EXP" else "${rowExpDays}d",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = if (rowExpDays <= 0) androidx.compose.ui.graphics.Color.White else scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append("${doc.pages.size}p")
                            doc.lastExportedSizeBytes?.let { append(" · ${VaultRepository.formatBytes(it)}") }
                            append(" · $dateText")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = scheme.onSurfaceVariant)
            }
        }
    }
}
