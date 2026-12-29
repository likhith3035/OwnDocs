package com.likhith.auradocs.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.data.FilterPreset
import com.likhith.auradocs.data.ImageAdjustments
import com.likhith.auradocs.data.ScanPage
import com.likhith.auradocs.data.SmartFolders
import com.likhith.auradocs.pipeline.ExamComboPack
import com.likhith.auradocs.pipeline.OcrScript
import com.likhith.auradocs.pipeline.PortalPreset
import com.likhith.auradocs.pipeline.PortalPresets
import com.likhith.auradocs.pipeline.SmartNamer
import com.likhith.auradocs.R
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import com.likhith.auradocs.ui.components.WHATSAPP_GREEN
import com.likhith.auradocs.ui.components.WhatsAppIcon
import com.likhith.auradocs.ui.components.appText
import java.io.File
import kotlin.math.roundToInt

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditorScreen(
    doc: AuraDocument,
    selectedPageIndex: Int,
    onBack: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onRename: (String) -> Unit,
    onModeChange: (DocMode) -> Unit,
    onFolderChange: (String) -> Unit,
    onExpiryChange: (Long?) -> Unit,
    onTogglePin: () -> Unit,
    onQuickShare: () -> Unit,
    onQuickWhatsApp: () -> Unit,
    onPrintDoc: () -> Unit,
    onToggleLock: () -> Unit,
    onFilterSelect: (FilterPreset) -> Unit,
    onAdjustmentsApply: (ImageAdjustments) -> Unit,
    onRotate: () -> Unit,
    onOpenCrop: (ScanPage) -> Unit,
    onOpenSign: (ScanPage) -> Unit,
    onOpenTextStamp: (ScanPage) -> Unit,
    onOpenAnnotate: (ScanPage) -> Unit,
    onSplitBookSpread: () -> Unit,
    onOpenRedact: (ScanPage) -> Unit,
    onOpenWatermark: (ScanPage) -> Unit,
    onOpenReorder: () -> Unit,
    onRunOcr: (OcrScript) -> Unit,
    onExportSearchablePdf: () -> Unit,
    onExportPassportSheet: () -> Unit,
    onExportComboPack: (ExamComboPack) -> Unit,
    onMovePage: (Int) -> Unit,
    onReorderPage: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemovePage: () -> Unit,
    onAddPagesScan: () -> Unit,
    onAddPagesGallery: () -> Unit,
    onExportPdf: (targetMaxKb: Int?, idCardSheet: Boolean, savePublic: Boolean) -> Unit,
    onExportImage: (preset: PortalPreset?, customKb: Int?, savePublic: Boolean) -> Unit,
    onDeleteDoc: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val safeIndex = selectedPageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0))
    val activePage = doc.pages.getOrNull(safeIndex)
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(doc.title) { mutableStateOf(doc.title) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showOcrChoice by remember { mutableStateOf(false) }
    var customKbText by remember { mutableStateOf("100") }
    var compareMode by remember { mutableStateOf(false) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTunePanel by remember { mutableStateOf(false) }
    var showExpiryDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showAddPageDialog by remember { mutableStateOf(false) }
    var showModeDialog by remember { mutableStateOf(false) }

    if (showAddPageDialog) {
        AlertDialog(
            onDismissRequest = { showAddPageDialog = false },
            title = { Text("Add Page", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showAddPageDialog = false; onAddPagesScan() },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (doc.mode == DocMode.ID_CARD && doc.pages.size == 1) "Scan Back Side" else "Smart Scan Page", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showAddPageDialog = false; onAddPagesGallery() },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import from Gallery")
                    }
                    OutlinedButton(
                        onClick = { showAddPageDialog = false; onSplitBookSpread() },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Split 2-Page Book Spread")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddPageDialog = false }) { Text("Cancel") } },
        )
    }

    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false },
            title = { Text("Document Type", fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DocMode.entries.forEach { mode ->
                        AuraModePill(
                            label = mode.shortLabel,
                            selected = doc.mode == mode,
                            onClick = { onModeChange(mode); showModeDialog = false },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showModeDialog = false }) { Text("Close") } },
        )
    }
    var tuneBright by remember(activePage?.id, activePage?.adjustments) { mutableFloatStateOf(activePage?.adjustments?.brightness ?: 0f) }
    var tuneContrast by remember(activePage?.id, activePage?.adjustments) { mutableFloatStateOf(activePage?.adjustments?.contrast ?: 1f) }
    var tuneShadow by remember(activePage?.id, activePage?.adjustments) { mutableFloatStateOf(activePage?.adjustments?.shadowLift ?: 0f) }

    if (showExpiryDialog) {
        val daysLeft = doc.daysUntilExpiry()
        AlertDialog(
            onDismissRequest = { showExpiryDialog = false },
            title = { Text("Expiry Reminder (Offline)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (daysLeft != null) "Currently set: ${if (daysLeft <= 0) "Expired" else "$daysLeft days left"}"
                        else "Set an offline alert 30 days before your ID/Passport/License expires.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("30d" to 30L, "90d" to 90L, "6 mo" to 180L, "1 yr" to 365L, "5 yr" to 1825L).forEach { (label, days) ->
                            AuraModePill(
                                label = label,
                                selected = false,
                                onClick = {
                                    showExpiryDialog = false
                                    onExpiryChange(System.currentTimeMillis() + days * 86_400_000L)
                                },
                            )
                        }
                    }
                    if (doc.expiryDateMs != null) {
                        TextButton(onClick = { showExpiryDialog = false; onExpiryChange(null) }) {
                            Text("Clear reminder")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showExpiryDialog = false }) { Text("Close") } },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Document?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"${doc.title}\" and all ${doc.pages.size} page(s) will be removed permanently from your vault.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(50),
                    onClick = { showDeleteConfirm = false; onDeleteDoc() },
                ) { Text("Yes, Delete", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("No, Keep") }
            },
        )
    }

    val smartSuggestion = remember(activePage?.ocrText, doc.title) {
        val suggested = activePage?.let { SmartNamer.suggestName(it.ocrText) }
        if (suggested != null && !doc.title.equals(suggested, ignoreCase = true)) suggested else null
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SmartFolders.PRESETS.forEach { preset ->
                            AuraModePill(
                                label = preset,
                                selected = doc.folder == preset,
                                onClick = { onFolderChange(preset); showFolderDialog = false },
                            )
                        }
                    }
                    TextButton(onClick = { onFolderChange(""); showFolderDialog = false }) {
                        Text("Remove from folder")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFolderDialog = false }) { Text("Done") } },
        )
    }

    if (showOcrChoice) {
        AlertDialog(
            onDismissRequest = { showOcrChoice = false },
            title = { Text("Extract Text (Offline OCR)") },
            text = { Text("Choose script on this page. Runs locally with zero upload.") },
            confirmButton = {
                TextButton(onClick = { showOcrChoice = false; onRunOcr(OcrScript.ENGLISH) }) { Text("English") }
            },
            dismissButton = {
                TextButton(onClick = { showOcrChoice = false; onRunOcr(OcrScript.HINDI) }) { Text("Hindi") }
            },
        )
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename Document") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Document name") },
                )
            },
            confirmButton = {
                TextButton(onClick = { onRename(renameText); showRename = false }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancel") }
            },
        )
    }

    if (showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            containerColor = scheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Convert & Export", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                Text(
                    "Choose exact output format — everything runs offline on your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )

                // Standard & specialty print sheets
                Button(
                    onClick = { showExportSheet = false; onExportPdf(null, false, true) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Full Quality PDF (${doc.pages.size} page${if (doc.pages.size == 1) "" else "s"})", fontWeight = FontWeight.Bold)
                }

                if (doc.pages.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showExportSheet = false; onExportPdf(null, true, true) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.4f)),
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ID Card A4 Sheet (Real 85.6 × 54 mm)")
                    }
                    OutlinedButton(
                        onClick = { showExportSheet = false; onExportPassportSheet() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.4f)),
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("4×6\" Passport Photo Sheet (8 × 35×45 mm)")
                    }
                    OutlinedButton(
                        onClick = { showExportSheet = false; onExportSearchablePdf() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.4f)),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.TextSnippet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Searchable OCR PDF (Ctrl+F Ready)")
                    }
                    OutlinedButton(
                        onClick = { showExportSheet = false; onPrintDoc() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.4f)),
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print Directly (Wi-Fi / USB Printer)")
                    }
                }

                Text("Exam-Portal Combo Packs (1-Tap ZIP)", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                Text(
                    "Bundles exact Photo + saved Signature + compressed PDF inside one ready ZIP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                PortalPresets.EXAM_COMBO_PACKS.forEach { pack ->
                    AuraHairlineCard(
                        onClick = { showExportSheet = false; onExportComboPack(pack) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pack.title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                                Text(pack.subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = scheme.onSurfaceVariant)
                        }
                    }
                }

                Text("Exact-KB PDF Compression", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(50, 100, 200, 300, 500).forEach { kb ->
                        AuraModePill(
                            label = "PDF ≤ ${kb} KB",
                            selected = false,
                            onClick = { showExportSheet = false; onExportPdf(kb, false, true) },
                        )
                    }
                }

                Text("Portal Image Presets (Current Page)", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                PortalPresets.ALL_PRESETS.filter { !it.isPdf }.forEach { preset ->
                    AuraHairlineCard(
                        onClick = { showExportSheet = false; onExportImage(preset, null, true) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                                Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.Compress, contentDescription = null, tint = scheme.onSurfaceVariant)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customKbText,
                        onValueChange = { customKbText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Custom KB") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val kb = customKbText.toIntOrNull()?.coerceIn(10, 5000) ?: 100
                            showExportSheet = false
                            onExportImage(null, kb, true)
                        },
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("JPG")
                    }
                    OutlinedButton(
                        onClick = {
                            val kb = customKbText.toIntOrNull()?.coerceIn(10, 5000) ?: 100
                            showExportSheet = false
                            onExportPdf(kb, false, true)
                        },
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("PDF")
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onBackground)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { showRename = true },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = doc.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = scheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = buildString {
                            append(doc.mode.label)
                            if (doc.folder.isNotBlank()) append(" · ${doc.folder}")
                            append(" · ${doc.pages.size}p")
                        },
                        style = MaterialTheme.typography.bodySmall,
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
            // Ultra-clean top bar: WhatsApp direct + Overflow menu (Share & Export live in dedicated bottom bar)
            IconButton(onClick = onQuickWhatsApp) {
                WhatsAppIcon(size = 21.dp, tint = WHATSAPP_GREEN)
            }
            Box {
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = scheme.onSurfaceVariant)
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Document Type (${doc.mode.shortLabel})") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        onClick = { showOverflowMenu = false; showModeDialog = true },
                    )
                    DropdownMenuItem(
                        text = { Text(if (doc.pinned) "Unpin from Top" else "Pin to Top") },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                        onClick = { showOverflowMenu = false; onTogglePin() },
                    )
                    DropdownMenuItem(
                        text = { Text("Expiry Reminder") },
                        leadingIcon = { Icon(Icons.Rounded.Event, contentDescription = null) },
                        onClick = { showOverflowMenu = false; showExpiryDialog = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Move to Folder") },
                        leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                        onClick = { showOverflowMenu = false; showFolderDialog = true },
                    )
                    DropdownMenuItem(
                        text = { Text(if (doc.locked) "Unlock Document" else "Lock Document") },
                        leadingIcon = { Icon(if (doc.locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                        onClick = { showOverflowMenu = false; onToggleLock() },
                    )
                    DropdownMenuItem(
                        text = { Text("Split 2-Page Book Spread") },
                        leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                        onClick = { showOverflowMenu = false; onSplitBookSpread() },
                    )
                    DropdownMenuItem(
                        text = { Text("Print PDF") },
                        leadingIcon = { Icon(Icons.Rounded.Print, contentDescription = null) },
                        onClick = { showOverflowMenu = false; onPrintDoc() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Document") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = { showOverflowMenu = false; showDeleteConfirm = true },
                    )
                }
            }
        }

        // Single clean filter pill strip with disciplined emerald active ring
        if (activePage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = PAGE_GUTTER, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPreset.entries.forEach { preset ->
                    val selected = activePage.filter == preset
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.14f) else scheme.surfaceContainer,
                        border = BorderStroke(
                            0.9.dp,
                            if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.8f) else scheme.outline.copy(alpha = 0.30f),
                        ),
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onFilterSelect(preset) },
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (activePage.ocrText.isNotBlank()) OFFLINE_DOT_GREEN.copy(alpha = 0.14f) else scheme.surfaceContainer,
                    border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.30f)),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { showOcrChoice = true },
                ) {
                    Text(
                        text = "Text (OCR)",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // One-tap Smart Name suggestion chip from offline OCR
        if (smartSuggestion != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = scheme.surfaceContainerHigh,
                border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .padding(horizontal = PAGE_GUTTER, vertical = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onRename(smartSuggestion) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Rename to \"$smartSuggestion\"",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Blur warning chip if detected on-device
        if (activePage?.blurWarning == true) {
            Surface(
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = scheme.surfaceContainerHigh,
                border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.3f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(15.dp))
                    Text(
                        text = "This page looks slightly blurry — verify text before portal upload.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurface,
                    )
                }
            }
        }

        // Main preview canvas with smooth HorizontalPager swipe + Before/After Split Slider
        val pagerState = rememberPagerState(
            initialPage = safeIndex,
            pageCount = { doc.pages.size.coerceAtLeast(1) },
        )
        LaunchedEffect(safeIndex) {
            if (doc.pages.isNotEmpty() && pagerState.currentPage != safeIndex) {
                pagerState.animateScrollToPage(safeIndex)
            }
        }
        LaunchedEffect(pagerState.settledPage) {
            if (doc.pages.isNotEmpty() && pagerState.settledPage != safeIndex) {
                onSelectPage(pagerState.settledPage)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = PAGE_GUTTER, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerLow)
                .border(0.8.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (doc.pages.isNotEmpty()) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !compareMode && doc.pages.size > 1,
                    modifier = Modifier.fillMaxSize(),
                ) { pageIdx ->
                    val pageItem = doc.pages[pageIdx]
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Crossfade(
                            targetState = compareMode && pageIdx == safeIndex && File(pageItem.originalPath).exists(),
                            label = "editorCompare-$pageIdx",
                        ) { showingCompare ->
                            if (showingCompare) {
                                BeforeAfterSliderPreview(
                                    originalPath = pageItem.originalPath,
                                    processedPath = pageItem.processedPath,
                                    splitFraction = splitFraction,
                                    onSplitChange = { splitFraction = it },
                                )
                            } else {
                                AsyncImage(
                                    model = File(pageItem.processedPath),
                                    contentDescription = pageItem.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(10.dp),
                                )
                            }
                        }
                    }
                }
                if (activePage != null) {
                    // Floating page indicator pill inside canvas
                    if (!compareMode) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scheme.background.copy(alpha = 0.84f),
                            border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        ) {
                            Text(
                                text = "Page ${safeIndex + 1}/${doc.pages.size} · ${activePage.filter.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onBackground,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                    // Floating Before / After quick pill inside preview frame
                    if (File(activePage.originalPath).exists()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (compareMode) scheme.onBackground else scheme.background.copy(alpha = 0.84f),
                            border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { compareMode = !compareMode },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Compare,
                                    contentDescription = null,
                                    tint = if (compareMode) scheme.background else scheme.onBackground,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (compareMode) appText(R.string.ed_done) else appText(R.string.ed_compare),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (compareMode) scheme.background else scheme.onBackground,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Centered ‹  1 / N  › pager + balanced emerald-ringed thumbnail strip
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainer,
                    border = BorderStroke(0.7.dp, scheme.outline.copy(alpha = 0.3f)),
                ) {
                    IconButton(
                        onClick = { onSelectPage((safeIndex - 1).coerceAtLeast(0)) },
                        enabled = safeIndex > 0,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous", modifier = Modifier.size(15.dp))
                    }
                }
                Text(
                    text = "${safeIndex + 1} / ${doc.pages.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onBackground,
                )
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainer,
                    border = BorderStroke(0.7.dp, scheme.outline.copy(alpha = 0.3f)),
                ) {
                    IconButton(
                        onClick = { onSelectPage((safeIndex + 1).coerceAtMost(doc.pages.lastIndex)) },
                        enabled = safeIndex < doc.pages.lastIndex,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next", modifier = Modifier.size(15.dp))
                    }
                }
            }

            val haptics = LocalHapticFeedback.current
            val density = LocalDensity.current
            val thumbStepPx = with(density) { (48.dp + 8.dp).toPx() }
            var draggingPageId by remember { mutableStateOf<String?>(null) }
            var dragStartIdx by remember { mutableIntStateOf(-1) }
            var dragTargetIdx by remember { mutableIntStateOf(-1) }
            var dragOffsetX by remember { mutableFloatStateOf(0f) }
            val currentPages by rememberUpdatedState(doc.pages)
            val currentOnReorder by rememberUpdatedState(onReorderPage)

            if (doc.pages.size > 1) {
                Text(
                    text = if (draggingPageId != null) {
                        "Drop at page ${dragTargetIdx + 1}"
                    } else {
                        "Swipe preview or hold thumbnail to drag"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (draggingPageId != null) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                doc.pages.forEachIndexed { idx, p ->
                    val selected = idx == safeIndex
                    val isDragging = draggingPageId == p.id
                    val shiftX = when {
                        isDragging -> dragOffsetX
                        draggingPageId != null && dragStartIdx >= 0 && dragTargetIdx >= 0 -> {
                            when {
                                dragStartIdx < dragTargetIdx && idx in (dragStartIdx + 1)..dragTargetIdx -> -thumbStepPx
                                dragStartIdx > dragTargetIdx && idx in dragTargetIdx until dragStartIdx -> thumbStepPx
                                else -> 0f
                            }
                        }
                        else -> 0f
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            if (isDragging || selected) 2.dp else 0.8.dp,
                            if (isDragging || selected) OFFLINE_DOT_GREEN else scheme.outline.copy(alpha = 0.32f),
                        ),
                        shadowElevation = if (isDragging) 10.dp else 0.dp,
                        modifier = Modifier
                            .size(width = 48.dp, height = 60.dp)
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                translationX = shiftX
                                scaleX = if (isDragging) 1.12f else 1f
                                scaleY = if (isDragging) 1.12f else 1f
                            }
                            .pointerInput(p.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        val start = currentPages.indexOfFirst { it.id == p.id }
                                        if (start >= 0 && currentPages.size > 1) {
                                            draggingPageId = p.id
                                            dragStartIdx = start
                                            dragTargetIdx = start
                                            dragOffsetX = 0f
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        if (draggingPageId == p.id) {
                                            change.consume()
                                            dragOffsetX += dragAmount.x
                                            val deltaSlots = (dragOffsetX / thumbStepPx).roundToInt()
                                            val nextTarget = (dragStartIdx + deltaSlots).coerceIn(0, currentPages.lastIndex)
                                            if (nextTarget != dragTargetIdx) {
                                                dragTargetIdx = nextTarget
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (draggingPageId == p.id) {
                                            val from = dragStartIdx
                                            val to = dragTargetIdx
                                            draggingPageId = null
                                            dragStartIdx = -1
                                            dragTargetIdx = -1
                                            dragOffsetX = 0f
                                            if (from >= 0 && to >= 0 && from != to) {
                                                currentOnReorder(from, to)
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        draggingPageId = null
                                        dragStartIdx = -1
                                        dragTargetIdx = -1
                                        dragOffsetX = 0f
                                    },
                                )
                            }
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = draggingPageId == null) { onSelectPage(idx) },
                    ) {
                        AsyncImage(
                            model = File(p.processedPath),
                            contentDescription = p.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.surfaceContainer,
                    border = BorderStroke(0.9.dp, scheme.outline.copy(alpha = 0.38f)),
                    modifier = Modifier
                        .size(width = 48.dp, height = 60.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showAddPageDialog = true },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+", fontSize = 22.sp, color = scheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Collapsible manual Brightness / Contrast / Shadow Lift drawer (for uneven hostel lighting)
        if (showTunePanel && activePage != null) {
            AuraHairlineCard(modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 4.dp)) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Bright", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(56.dp), color = scheme.onSurfaceVariant)
                        Slider(value = tuneBright, onValueChange = { tuneBright = it }, valueRange = -50f..50f, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Contrast", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(56.dp), color = scheme.onSurfaceVariant)
                        Slider(value = tuneContrast, onValueChange = { tuneContrast = it }, valueRange = 0.7f..1.7f, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Shadows", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(56.dp), color = scheme.onSurfaceVariant)
                        Slider(value = tuneShadow, onValueChange = { tuneShadow = it }, valueRange = 0f..1f, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            tuneBright = 0f; tuneContrast = 1f; tuneShadow = 0f
                            onAdjustmentsApply(ImageAdjustments())
                        }) { Text("Reset") }
                        Button(
                            shape = RoundedCornerShape(50),
                            onClick = {
                                onAdjustmentsApply(ImageAdjustments(tuneBright, tuneContrast, tuneShadow))
                                showTunePanel = false
                            },
                        ) { Text("Apply") }
                    }
                }
            }
        }

        // Hairline Tray of Rounded-Square Tool Tiles
        if (activePage != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surfaceContainerLow,
                border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EditorActionChip(Icons.Rounded.Crop, appText(R.string.ed_crop)) { onOpenCrop(activePage) }
                    EditorActionChip(Icons.AutoMirrored.Rounded.RotateRight, appText(R.string.ed_rotate)) { onRotate() }
                    EditorActionChip(Icons.Rounded.Tune, appText(R.string.ed_tune), activeDot = !activePage.adjustments.isNeutral() || showTunePanel) { showTunePanel = !showTunePanel }
                    EditorActionChip(Icons.Rounded.TextFields, appText(R.string.ed_text), activeDot = activePage.textStamps.isNotEmpty()) { onOpenTextStamp(activePage) }
                    EditorActionChip(Icons.Rounded.Draw, appText(R.string.ed_sign), activeDot = activePage.stamps.isNotEmpty()) { onOpenSign(activePage) }
                    EditorActionChip(Icons.Rounded.Brush, appText(R.string.ed_annotate), activeDot = activePage.markupOverlayPath != null) { onOpenAnnotate(activePage) }
                    EditorActionChip(Icons.Rounded.VisibilityOff, appText(R.string.ed_mask), activeDot = activePage.redactions.isNotEmpty()) { onOpenRedact(activePage) }
                    EditorActionChip(Icons.AutoMirrored.Rounded.BrandingWatermark, appText(R.string.ed_mark), activeDot = activePage.watermark != null) { onOpenWatermark(activePage) }
                    EditorActionChip(Icons.Rounded.GridView, appText(R.string.ed_pages)) { onOpenReorder() }
                    if (doc.pages.size > 1) {
                        EditorActionChip(Icons.Rounded.DeleteOutline, appText(R.string.ed_drop)) { onRemovePage() }
                    }
                }
            }
        }

        // Dedicated Bottom 2-Button Action Bar (Share + Export PDF)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onQuickShare,
                shape = RoundedCornerShape(50),
                border = BorderStroke(0.9.dp, scheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.weight(0.75f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = scheme.onSurface)
                Spacer(Modifier.width(6.dp))
                Text(appText(R.string.btn_share), fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            }
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF22C55E), Color(0xFF16A34A))))
                    .clickable { showExportSheet = true },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(appText(R.string.btn_export_pdf), fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun EditorActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    activeDot: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.35f)
        activeDot -> OFFLINE_DOT_GREEN
        else -> scheme.onSurface
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 3.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (activeDot) OFFLINE_DOT_GREEN.copy(alpha = 0.14f) else scheme.surfaceContainerHigh,
            border = BorderStroke(
                0.7.dp,
                if (activeDot) OFFLINE_DOT_GREEN.copy(alpha = 0.6f) else scheme.outline.copy(alpha = 0.22f),
            ),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = if (activeDot) FontWeight.Bold else FontWeight.Medium,
            color = if (activeDot) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun BeforeAfterSliderPreview(
    originalPath: String,
    processedPath: String,
    splitFraction: Float,
    onSplitChange: (Float) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onSplitChange((change.position.x / w).coerceIn(0.05f, 0.95f))
                }
            },
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val handleX = (widthPx * splitFraction).roundToInt()

        // Right layer: Processed scan
        AsyncImage(
            model = File(processedPath),
            contentDescription = "Processed",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // Left clipped layer: Original untouched photo
        val leftClip = remember(splitFraction) {
            GenericShape { size, _ ->
                moveTo(0f, 0f)
                lineTo(size.width * splitFraction, 0f)
                lineTo(size.width * splitFraction, size.height)
                lineTo(0f, size.height)
                close()
            }
        }
        AsyncImage(
            model = File(originalPath),
            contentDescription = "Original",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().clip(leftClip),
        )

        // Vertical hairline divider + circular handle
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(2.dp)
                .offset { IntOffset(handleX - 1, 0) }
                .background(scheme.onBackground),
        )
        Surface(
            shape = CircleShape,
            color = scheme.onBackground,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(28.dp)
                .align(Alignment.CenterStart)
                .offset { IntOffset(handleX - with(density) { 14.dp.roundToPx() }, 0) },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Compare,
                    contentDescription = "Drag to compare",
                    tint = scheme.background,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Micro labels
        Surface(
            shape = RoundedCornerShape(50),
            color = scheme.background.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
        ) {
            Text(
                text = "ORIGINAL",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onBackground,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = scheme.background.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
        ) {
            Text(
                text = "PROCESSED",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onBackground,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}
