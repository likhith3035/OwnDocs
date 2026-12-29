package com.likhith.auradocs.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likhith.auradocs.R
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.data.VaultRepository
import com.likhith.auradocs.pipeline.SmartSearchEngine
import com.likhith.auradocs.ui.ThemePreference
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.BrandIcons
import com.likhith.auradocs.ui.components.CameraGuideMiniGraphic
import com.likhith.auradocs.ui.components.CompressionLabMiniGraphic
import com.likhith.auradocs.ui.components.ConvertHubMiniGraphic
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import com.likhith.auradocs.ui.components.PassportGridMiniGraphic
import com.likhith.auradocs.ui.components.PrivacyOfflinePill
import com.likhith.auradocs.ui.components.VoiceSearchIconButton
import com.likhith.auradocs.ui.components.WHATSAPP_GREEN
import com.likhith.auradocs.ui.components.WhatsAppIcon
import com.likhith.auradocs.ui.components.WordStudioMiniGraphic
import com.likhith.auradocs.ui.components.appText
import java.io.File

private data class StudioTileItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val badge: String? = null,
    val onClick: () -> Unit,
)

@Composable
fun ToolsScreen(
    savedSignatures: List<File>,
    onStartScan: (DocMode) -> Unit,
    onImportGallery: (DocMode) -> Unit,
    onMergePdfs: (List<Uri>) -> Unit,
    onExtractPdf: (Uri, String) -> Unit,
    onCompressPdf: (Uri, Int) -> Unit,
    onLockPdf: (Uri, String, Boolean) -> Unit,
    onUnlockPdf: (Uri, String) -> Unit,
    onPdfToImages: (Uri) -> Unit,
    onSaveSignature: (Bitmap) -> Unit,
    onExtractSignaturePhoto: (Uri) -> Unit,
    onOpenWhatsAppDirect: () -> Unit,
    onOpenNewWordDoc: () -> Unit,
    onOpenCompressionLab: () -> Unit,
    onOpenConvertHub: () -> Unit,
    onOpenCameraStudio: () -> Unit,
    onOpenPassportStudio: () -> Unit,
    onOpenPdfPicker: (Uri, PdfPickerPurpose) -> Unit,
    onExportNUpPdf: (Uri, Int) -> Unit,
    onConvertDarkSlidesToWhite: (Uri) -> Unit,
    onStampPdfFooter: (Uri, String, Boolean) -> Unit,
    appLanguage: String = "system",
) {
    val scheme = MaterialTheme.colorScheme
    var splitUri by remember { mutableStateOf<Uri?>(null) }
    var splitRange by remember { mutableStateOf("1-2") }
    var compressUri by remember { mutableStateOf<Uri?>(null) }
    var compressKb by remember { mutableStateOf("500") }
    var lockUri by remember { mutableStateOf<Uri?>(null) }
    var lockPassword by remember { mutableStateOf("") }
    var lockPrintOnly by remember { mutableStateOf(true) }
    var unlockUri by remember { mutableStateOf<Uri?>(null) }
    var unlockPassword by remember { mutableStateOf("") }
    var showSignaturePad by remember { mutableStateOf(false) }
    var activeCategory by remember { mutableIntStateOf(0) } // 0=All, 1=Studios, 2=PDF, 3=Image, 4=Sign
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val mergePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> if (uris.isNotEmpty()) onMergePdfs(uris) }

    val splitPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onOpenPdfPicker(uri, PdfPickerPurpose.EXTRACT_PDF) }

    val compressPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) { compressKb = "500"; compressUri = uri } }

    val lockPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) { lockPassword = ""; lockUri = uri } }

    val unlockPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) { unlockPassword = ""; unlockUri = uri } }

    val pdfToImgPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onOpenPdfPicker(uri, PdfPickerPurpose.TO_IMAGES) }

    val signPdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onOpenPdfPicker(uri, PdfPickerPurpose.SIGN_PAGE) }

    var pendingNUpCount by remember { mutableIntStateOf(4) }
    var showNUpDialog by remember { mutableStateOf(false) }
    val nUpPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onExportNUpPdf(uri, pendingNUpCount) }

    val whiteSlidesPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onConvertDarkSlidesToWhite(uri) }

    var showFooterDialog by remember { mutableStateOf(false) }
    var footerText by remember { mutableStateOf("") }
    var footerPageNums by remember { mutableStateOf(true) }
    val footerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onStampPdfFooter(uri, footerText, footerPageNums) }

    if (showNUpDialog) {
        AlertDialog(
            onDismissRequest = { showNUpDialog = false },
            title = { Text("N-Up Lecture Print Saver") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pack multiple slides or pages onto each A4 sheet to save paper & printing cost.", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(2, 4, 6).forEach { n ->
                            AuraModePill("$n-in-1", selected = pendingNUpCount == n, onClick = { pendingNUpCount = n }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showNUpDialog = false
                    nUpPicker.launch(arrayOf("application/pdf"))
                }) { Text("Pick PDF") }
            },
            dismissButton = { TextButton(onClick = { showNUpDialog = false }) { Text("Cancel") } },
        )
    }

    if (showFooterDialog) {
        AlertDialog(
            onDismissRequest = { showFooterDialog = false },
            title = { Text("Page Numbers & Footer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = footerText,
                        onValueChange = { footerText = it },
                        label = { Text("Footer (e.g. Name · Roll No.)") },
                        singleLine = true,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Add 'Page X of N'", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = footerPageNums, onCheckedChange = { footerPageNums = it })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showFooterDialog = false
                    footerPicker.launch(arrayOf("application/pdf"))
                }) { Text("Pick PDF") }
            },
            dismissButton = { TextButton(onClick = { showFooterDialog = false }) { Text("Cancel") } },
        )
    }

    val sigPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) onExtractSignaturePhoto(uri) }

    if (lockUri != null) {
        AlertDialog(
            onDismissRequest = { lockUri = null },
            title = { Text("Lock PDF (AES-256)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lockPassword,
                        onValueChange = { lockPassword = it },
                        label = { Text("Password (min 4 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Print-only (block copy/edit)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = lockPrintOnly, onCheckedChange = { lockPrintOnly = it })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val u = lockUri; val pw = lockPassword
                    lockUri = null
                    if (u != null) onLockPdf(u, pw, lockPrintOnly)
                }) { Text("Lock PDF") }
            },
            dismissButton = { TextButton(onClick = { lockUri = null }) { Text("Cancel") } },
        )
    }

    if (unlockUri != null) {
        AlertDialog(
            onDismissRequest = { unlockUri = null },
            title = { Text("Unlock PDF Locally") },
            text = {
                OutlinedTextField(
                    value = unlockPassword,
                    onValueChange = { unlockPassword = it },
                    label = { Text("Current PDF password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val u = unlockUri; val pw = unlockPassword
                    unlockUri = null
                    if (u != null) onUnlockPdf(u, pw)
                }) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { unlockUri = null }) { Text("Cancel") } },
        )
    }

    if (compressUri != null) {
        AlertDialog(
            onDismissRequest = { compressUri = null },
            title = { Text("Compress PDF (Target KB)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(300, 500, 1000, 2000).forEach { kb ->
                            AuraModePill(
                                label = if (kb >= 1000) "${kb / 1000}MB" else "${kb}KB",
                                selected = compressKb == kb.toString(),
                                onClick = { compressKb = kb.toString() },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = compressKb,
                        onValueChange = { compressKb = it.filter(Char::isDigit).take(5) },
                        label = { Text("Max size (KB)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val u = compressUri
                    val kb = compressKb.toIntOrNull()?.coerceIn(50, 20000) ?: 500
                    compressUri = null
                    if (u != null) onCompressPdf(u, kb)
                }) { Text("Compress") }
            },
            dismissButton = { TextButton(onClick = { compressUri = null }) { Text("Cancel") } },
        )
    }

    if (splitUri != null) {
        AlertDialog(
            onDismissRequest = { splitUri = null },
            title = { Text("Extract PDF Pages") },
            text = {
                OutlinedTextField(
                    value = splitRange,
                    onValueChange = { splitRange = it },
                    label = { Text("Pages (e.g. 1-3, 5)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val u = splitUri
                    splitUri = null
                    if (u != null) onExtractPdf(u, splitRange)
                }) { Text("Extract") }
            },
            dismissButton = { TextButton(onClick = { splitUri = null }) { Text("Cancel") } },
        )
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            onDismiss = { showSignaturePad = false },
            onSave = { bmp ->
                showSignaturePad = false
                onSaveSignature(bmp)
            },
        )
    }

    val studios = listOf(
        StudioTileItem(Icons.Rounded.Badge, appText(R.string.tool_id_studio), appText(R.string.tool_id_studio_sub), "POPULAR", { onStartScan(DocMode.ID_CARD) }),
        StudioTileItem(Icons.Rounded.Compress, appText(R.string.tool_exact_kb), appText(R.string.tool_exact_kb_sub), "EXACT KB", { onImportGallery(DocMode.PORTAL_MEDIA) }),
        StudioTileItem(Icons.AutoMirrored.Rounded.BrandingWatermark, appText(R.string.tool_watermark), appText(R.string.tool_watermark_sub), "SAFE ID", { onImportGallery(DocMode.ID_CARD) }),
        StudioTileItem(Icons.Rounded.VisibilityOff, appText(R.string.tool_redact), appText(R.string.tool_redact_sub), "PRIVACY", { onImportGallery(DocMode.ID_CARD) }),
        StudioTileItem(Icons.Rounded.PhotoLibrary, appText(R.string.tool_img_pdf), appText(R.string.tool_img_pdf_sub), null, { onImportGallery(DocMode.MULTI_PAGE) }),
    )

    val pdfTools = listOf(
        StudioTileItem(Icons.Rounded.Image, appText(R.string.tool_pdf_to_img), appText(R.string.tool_pdf_to_img_sub), "PICKER", { pdfToImgPicker.launch(arrayOf("application/pdf")) }),
        StudioTileItem(Icons.AutoMirrored.Rounded.CallSplit, appText(R.string.tool_split_pdf), appText(R.string.tool_split_pdf_sub), "VISUAL", { splitPicker.launch(arrayOf("application/pdf")) }),
        StudioTileItem(Icons.Rounded.Draw, appText(R.string.tool_sign_pdf), appText(R.string.tool_sign_pdf_sub), "SIGN", { signPdfPicker.launch(arrayOf("application/pdf")) }),
        StudioTileItem(Icons.AutoMirrored.Rounded.ViewQuilt, appText(R.string.tool_nup), appText(R.string.tool_nup_sub), "SAVE", { showNUpDialog = true }),
        StudioTileItem(Icons.Rounded.InvertColors, appText(R.string.tool_white_slides), appText(R.string.tool_white_slides_sub), "INK", { whiteSlidesPicker.launch(arrayOf("application/pdf")) }),
        StudioTileItem(Icons.Rounded.FormatListNumbered, appText(R.string.tool_page_nums), appText(R.string.tool_page_nums_sub), "NEW", { showFooterDialog = true }),
        StudioTileItem(Icons.Rounded.Compress, appText(R.string.tool_compress_pdf), appText(R.string.tool_compress_pdf_sub), null, { compressPicker.launch(arrayOf("application/pdf")) }),
        StudioTileItem(Icons.Rounded.Merge, appText(R.string.tool_merge_pdf), appText(R.string.tool_merge_pdf_sub), null, { mergePicker.launch(arrayOf("application/pdf")) }),
        StudioTileItem(Icons.Rounded.Lock, appText(R.string.tool_lock_pdf), appText(R.string.tool_lock_pdf_sub), "LOCK", { lockPicker.launch(arrayOf("application/pdf")) }),
        StudioTileItem(Icons.Rounded.LockOpen, appText(R.string.tool_unlock_pdf), appText(R.string.tool_unlock_pdf_sub), null, { unlockPicker.launch(arrayOf("application/pdf")) }),
    )

    val signTools = listOf(
        StudioTileItem(Icons.Rounded.Draw, appText(R.string.tool_draw_sign), "${savedSignatures.size} · ${appText(R.string.tool_draw_sign_sub)}", null, { showSignaturePad = true }),
        StudioTileItem(Icons.Rounded.AutoFixHigh, appText(R.string.tool_photo_sign), appText(R.string.tool_photo_sign_sub), "EASY", { sigPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }),
    )

    val q = searchQuery.trim()
    fun matches(title: String, sub: String) = SmartSearchEngine.matchesTool(q, title, sub)
    val filteredStudios = studios.filter { matches(it.title, it.subtitle) }
    val filteredPdf = pdfTools.filter { matches(it.title, it.subtitle) }
    val filteredSign = signTools.filter { matches(it.title, it.subtitle) }

    val showStudios = activeCategory == 0 || activeCategory == 1 || activeCategory == 3
    val showPdf = activeCategory == 0 || activeCategory == 2
    val showSign = activeCategory == 0 || activeCategory == 4

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(scheme.background),
        contentPadding = PaddingValues(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Brand Header matching Home Dashboard
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_splash_logo),
                    contentDescription = "OwnDocs",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(appText(R.string.tools_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = scheme.onBackground)
                    Text(appText(R.string.tools_subtitle), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainer,
                    border = BorderStroke(0.7.dp, scheme.outline.copy(alpha = 0.35f)),
                ) {
                    IconButton(onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search tools", tint = scheme.onSurface, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        if (showSearch) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tools (small, merge, sign, bg, adhar)…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VoiceSearchIconButton(
                                languageTag = appLanguage,
                                onResult = { searchQuery = it },
                            )
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Crisp Category Filter Pills
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    0 to appText(R.string.cat_all),
                    1 to appText(R.string.cat_photos),
                    2 to appText(R.string.cat_pdf),
                    4 to appText(R.string.cat_sign),
                ).forEach { (idx, label) ->
                    val selected = activeCategory == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.16f) else scheme.surfaceContainer,
                        border = BorderStroke(0.9.dp, if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.8f) else scheme.outline.copy(alpha = 0.30f)),
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { activeCategory = idx },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        // WhatsApp Direct Banner with subtle emerald diagonal sheen
        if (q.isEmpty() || matches("WhatsApp Direct", "send documents without saving")) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = scheme.surfaceContainerLow,
                    border = BorderStroke(0.85.dp, scheme.outline.copy(alpha = 0.36f)),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpenWhatsAppDirect),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, WHATSAPP_GREEN.copy(alpha = 0.10f))))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(WHATSAPP_GREEN.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            WhatsAppIcon(size = 22.dp, tint = WHATSAPP_GREEN)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(appText(R.string.wa_banner_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                            Text(appText(R.string.wa_banner_sub), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (showStudios && q.isEmpty()) {
            item { ToolsSectionHeader(Icons.Rounded.Layers, "Document Studios") }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlagshipGraphicTile(
                        title = appText(R.string.word_card_title),
                        subtitle = appText(R.string.word_card_sub),
                        badge = "DOCX",
                        graphic = { WordStudioMiniGraphic() },
                        onClick = onOpenNewWordDoc,
                        modifier = Modifier.weight(1f),
                    )
                    FlagshipGraphicTile(
                        title = appText(R.string.convert_card_title),
                        subtitle = appText(R.string.convert_card_sub),
                        badge = "EASY",
                        graphic = { ConvertHubMiniGraphic() },
                        onClick = onOpenConvertHub,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlagshipGraphicTile(
                        title = appText(R.string.compress_card_title),
                        subtitle = appText(R.string.compress_card_sub),
                        badge = "SMALL",
                        graphic = { CompressionLabMiniGraphic() },
                        onClick = onOpenCompressionLab,
                        modifier = Modifier.weight(1f),
                    )
                    FlagshipGraphicTile(
                        title = appText(R.string.camera_card_title),
                        subtitle = appText(R.string.camera_card_sub),
                        badge = "FREE",
                        graphic = { CameraGuideMiniGraphic() },
                        onClick = onOpenCameraStudio,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                AuraHairlineCard(onClick = onOpenPassportStudio) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PassportGridMiniGraphic()
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(appText(R.string.passport_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Surface(shape = RoundedCornerShape(4.dp), color = OFFLINE_DOT_GREEN.copy(alpha = 0.16f)) {
                                    Text(
                                        "2/4/6/8",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OFFLINE_DOT_GREEN,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(appText(R.string.passport_sub), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (showStudios && filteredStudios.isNotEmpty()) {
            if (q.isNotEmpty()) item { ToolsSectionHeader(Icons.Rounded.Image, "Image & Utility") }
            items(filteredStudios.chunked(2)) { pair -> StudioTileRow(pair) }
        }

        if (showPdf && filteredPdf.isNotEmpty()) {
            item { Spacer(Modifier.height(2.dp)) }
            item { ToolsSectionHeader(Icons.Rounded.PictureAsPdf, "PDF Tools") }
            items(filteredPdf.chunked(2)) { pair -> StudioTileRow(pair) }
        }

        if (showSign && filteredSign.isNotEmpty()) {
            item { Spacer(Modifier.height(2.dp)) }
            item { ToolsSectionHeader(Icons.Rounded.Draw, "Signature") }
            items(filteredSign.chunked(2)) { pair -> StudioTileRow(pair) }
        }
    }
}

@Composable
private fun ToolsSectionHeader(icon: ImageVector, title: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.padding(top = 2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = OFFLINE_DOT_GREEN, modifier = Modifier.size(17.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onBackground)
    }
}

@Composable
private fun FlagshipGraphicTile(
    title: String,
    subtitle: String,
    badge: String,
    graphic: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    AuraHairlineCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                graphic()
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StudioTileRow(pair: List<StudioTileItem>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        pair.forEach { item ->
            StudioGridTile(item = item, modifier = Modifier.weight(1f))
        }
        if (pair.size == 1) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun StudioGridTile(item: StudioTileItem, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    AuraHairlineCard(modifier = modifier, onClick = item.onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = scheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (item.badge != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = item.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SignaturePadDialog(
    onDismiss: () -> Unit,
    onSave: (Bitmap) -> Unit,
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasW by remember { mutableStateOf(900) }
    var canvasH by remember { mutableStateOf(380) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw Signature") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Sign inside the white box — exported as a transparent PNG.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { p ->
                                        canvasW = size.width.coerceAtLeast(100)
                                        canvasH = size.height.coerceAtLeast(100)
                                        activeStroke = listOf(p)
                                    },
                                    onDragEnd = {
                                        if (activeStroke.size > 1) strokes.add(activeStroke)
                                        activeStroke = emptyList()
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activeStroke = activeStroke + change.position
                                    },
                                )
                            },
                    ) {
                        val all = strokes + listOfNotNull(activeStroke.takeIf { it.size > 1 })
                        all.forEach { pts ->
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(
                                path = path,
                                color = Color(0xFF0A2472),
                                style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { strokes.clear(); activeStroke = emptyList() },
                    shape = RoundedCornerShape(50),
                ) { Text("Clear") }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bmp = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
                    val c = Canvas(bmp)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.rgb(10, 36, 114)
                        style = Paint.Style.STROKE
                        strokeWidth = 7f
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    strokes.forEach { pts ->
                        val p = AndroidPath().apply {
                            moveTo(pts.first().x, pts.first().y)
                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        c.drawPath(p, paint)
                    }
                    onSave(bmp)
                },
                enabled = strokes.isNotEmpty(),
                shape = RoundedCornerShape(50),
            ) { Text("Save PNG") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun SettingsScreen(
    themeMode: ThemePreference,
    appLanguage: String,
    onLanguageChange: (String) -> Unit,
    documentCount: Int,
    vaultSizeBytes: Long,
    cacheSizeBytes: Long,
    defaultCountryCode: String,
    vaultLockEnabled: Boolean,
    canUseBiometrics: Boolean,
    onThemeChange: (ThemePreference) -> Unit,
    onClearCache: () -> Unit,
    onCountryCodeChange: (String) -> Unit,
    onExportBackup: (String) -> Unit,
    onRestoreBackup: (Uri, String) -> Unit,
    onToggleVaultLock: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var restorePassword by remember { mutableStateOf("") }
    var showLicensesDialog by remember { mutableStateOf(false) }

    val restorePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) { restorePassword = ""; restoreUri = uri } }

    if (showLicensesDialog) {
        val uriHandler = LocalUriHandler.current
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Licenses & Disclaimer") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("OwnDocs Source License", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text(
                                "GNU General Public License v3.0 (GPL-3.0). Copyright (C) 2026 Kami Likhith (@likhith3035). Free to inspect, study, and contribute; forks must remain open-source under GPL-3.0.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Open-Source Libraries (Apache 2.0)", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text(
                                "PDFBox-Android (com.tom-roush), Coil 3, AndroidX Compose / Material 3 / CameraX / Biometric / ExifInterface / Core / Lifecycle, Kotlinx Coroutines & Serialization.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Google ML Kit (Proprietary Terms)", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text(
                                "ML Kit Document Scanner and Text Recognition (Latin & Devanagari) run on-device via Google Play Services under Google APIs Terms of Service. CameraX Studio provides a Play-Services-free fallback.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Test Dependency (EPL 1.0)", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text(
                                "JUnit 4 (local JVM tests only; not included in release APKs).",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Disclaimer & Trademarks", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text(
                                "Always double-check compressed PDFs, masked/redacted IDs, and OCR-converted Word documents before submitting to official exam, banking, government, or legal portals. " +
                                    "OwnDocs is an independent app not affiliated with CamScanner, iLovePDF, Microsoft Word, WhatsApp, or Google.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { uriHandler.openUri("https://www.gnu.org/licenses/gpl-3.0.html") }) {
                    Text("GPL-3.0")
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) { Text("Close") }
            },
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Export Encrypted Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Creates a single AES-256 encrypted .aurabackup file containing all vault documents & signatures.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = backupPassword,
                        onValueChange = { backupPassword = it },
                        label = { Text("Backup password (min 4 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val pw = backupPassword
                    showBackupDialog = false
                    backupPassword = ""
                    onExportBackup(pw)
                }) { Text("Create Backup") }
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Cancel") } },
        )
    }

    if (restoreUri != null) {
        AlertDialog(
            onDismissRequest = { restoreUri = null },
            title = { Text("Restore Vault Backup") },
            text = {
                OutlinedTextField(
                    value = restorePassword,
                    onValueChange = { restorePassword = it },
                    label = { Text("Backup password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val u = restoreUri; val pw = restorePassword
                    restoreUri = null; restorePassword = ""
                    if (u != null) onRestoreBackup(u, pw)
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { restoreUri = null }) { Text("Cancel") } },
        )
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(
                modifier = Modifier.padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(appText(R.string.settings_title), style = MaterialTheme.typography.displaySmall, color = scheme.onBackground)
                PrivacyOfflinePill(appText(R.string.settings_pill))
            }
        }

        // ── SECURITY & PRIVACY ──
        item { SettingsSectionHeader(appText(R.string.sec_security)) }
        item {
            SettingsGroupCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsIconBadge(Icons.Rounded.Fingerprint, OFFLINE_DOT_GREEN)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(appText(R.string.biometric_lock_title), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Text(
                            if (canUseBiometrics) appText(R.string.biometric_lock_on) else appText(R.string.biometric_lock_off),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = vaultLockEnabled,
                        enabled = canUseBiometrics || vaultLockEnabled,
                        onCheckedChange = onToggleVaultLock,
                    )
                }
                SettingsRowDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsIconBadge(Icons.Rounded.Shield, OFFLINE_DOT_GREEN)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(appText(R.string.privacy_title), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Text(
                            appText(R.string.privacy_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // ── PREFERENCES ──
        item { SettingsSectionHeader(appText(R.string.sec_preferences)) }
        item {
            SettingsGroupCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsIconBadge(Icons.Rounded.Translate, OFFLINE_DOT_GREEN)
                        Text(appText(R.string.language_title), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuraModePill(
                            label = appText(R.string.lang_system),
                            selected = appLanguage == "system",
                            onClick = { onLanguageChange("system") },
                        )
                        AuraModePill(
                            label = appText(R.string.lang_english),
                            selected = appLanguage == "en",
                            onClick = { onLanguageChange("en") },
                        )
                        AuraModePill(
                            label = appText(R.string.lang_telugu),
                            selected = appLanguage == "te",
                            onClick = { onLanguageChange("te") },
                        )
                    }
                }
                SettingsRowDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsIconBadge(Icons.Rounded.Palette, scheme.onSurface)
                        Text(appText(R.string.appearance_title), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { pref ->
                            AuraModePill(
                                label = pref.label,
                                selected = themeMode == pref,
                                onClick = { onThemeChange(pref) },
                            )
                        }
                    }
                }
                SettingsRowDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(WHATSAPP_GREEN.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            WhatsAppIcon(tint = WHATSAPP_GREEN, modifier = Modifier.size(18.dp))
                        }
                        Text("WhatsApp Direct Country Code", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("91" to "+91 IN", "1" to "+1 US", "44" to "+44 UK", "971" to "+971 AE").forEach { (code, label) ->
                            AuraModePill(
                                label = label,
                                selected = defaultCountryCode == code,
                                onClick = { onCountryCodeChange(code) },
                            )
                        }
                    }
                }
            }
        }

        // ── STORAGE & BACKUP ──
        item { SettingsSectionHeader(appText(R.string.sec_storage)) }
        item {
            SettingsGroupCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsIconBadge(Icons.Rounded.Storage, scheme.onSurface)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(appText(R.string.local_storage_title), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Text(
                            "${VaultRepository.formatBytes(vaultSizeBytes)} · Cache: ${VaultRepository.formatBytes(cacheSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        enabled = cacheSizeBytes > 0L,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) { Text(appText(R.string.action_clear), maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                }
                SettingsRowDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsIconBadge(Icons.Rounded.EnhancedEncryption, OFFLINE_DOT_GREEN)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(appText(R.string.backup_title), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text(
                                appText(R.string.backup_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { backupPassword = ""; showBackupDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text(appText(R.string.action_export_backup), maxLines = 1) }
                        OutlinedButton(
                            onClick = { restorePicker.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text(appText(R.string.action_restore), maxLines = 1) }
                    }
                }
            }
        }

        // ── LEGAL & ABOUT ──
        item { SettingsSectionHeader(appText(R.string.sec_legal)) }
        item {
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLicensesDialog = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsIconBadge(Icons.Rounded.Description, scheme.onSurface)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(appText(R.string.licenses_title), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Text(
                            appText(R.string.licenses_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                    )
                }
                SettingsRowDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsIconBadge(Icons.Rounded.Info, scheme.onSurfaceVariant)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Version", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Text(
                            "OwnDocs v1.0.0 · Pure-Kotlin Engine · 0 KB Cloud",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // ── DEVELOPER & PORTFOLIO ──
        item { SettingsSectionHeader(appText(R.string.sec_developer)) }
        item {
            val uriHandler = LocalUriHandler.current
            SettingsGroupCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_splash_logo),
                            contentDescription = "OwnDocs",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(46.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Kami Likhith", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                            Text("Creator · @likhith3035 · Built from scratch", style = MaterialTheme.typography.bodySmall, color = OFFLINE_DOT_GREEN, fontWeight = FontWeight.Medium)
                        }
                    }
                    Text(
                        "100% original Kotlin + Jetpack Compose app engineered from the ground up — custom OOXML (.docx) engine, CameraX Studio, PDFBox-Android, and AES-256 Vault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { uriHandler.openUri("https://devlikhith.vercel.app/") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("devlikhith.vercel.app", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsSocialButton(
                            icon = BrandIcons.GitHub,
                            label = "GitHub",
                            onClick = { uriHandler.openUri("https://github.com/likhith3035") },
                            modifier = Modifier.weight(1f),
                        )
                        SettingsSocialButton(
                            icon = BrandIcons.LinkedIn,
                            label = "LinkedIn",
                            onClick = { uriHandler.openUri("https://linkedin.com/in/likhith-kami") },
                            modifier = Modifier.weight(1f),
                        )
                        SettingsSocialButton(
                            icon = BrandIcons.Instagram,
                            label = "Instagram",
                            onClick = { uriHandler.openUri("https://www.instagram.com/lucky__likhith") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // ── MORE APPS ──
        item { SettingsSectionHeader(appText(R.string.sec_more_apps)) }
        item {
            val uriHandler = LocalUriHandler.current
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, scheme.outline.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF0EA5E9).copy(alpha = 0.08f),
                                    Color(0xFF8B5CF6).copy(alpha = 0.08f),
                                ),
                            ),
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_auramusic_logo),
                            contentDescription = "AuraMusic",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    "AuraMusic",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFF38BDF8).copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        "FREE · NO ADS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                "Android, Windows & Linux · Synced lyrics & offline downloads",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { uriHandler.openUri("https://auramusic-web-psi.vercel.app/") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.15f),
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Get AuraMusic", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                        SettingsSocialButton(
                            icon = BrandIcons.GitHub,
                            label = "GitHub",
                            onClick = { uriHandler.openUri("https://github.com/likhith3035/Auramusic") },
                            modifier = Modifier.weight(0.85f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, scheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        thickness = 0.6.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
        modifier = Modifier.padding(horizontal = 14.dp),
    )
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingsSocialButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, scheme.outline.copy(alpha = 0.35f)),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        modifier = modifier,
    ) {
        Icon(icon, contentDescription = label, tint = scheme.onSurface, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
    }
}
