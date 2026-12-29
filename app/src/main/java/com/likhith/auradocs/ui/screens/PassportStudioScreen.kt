package com.likhith.auradocs.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.likhith.auradocs.pipeline.CustomSizeMath
import com.likhith.auradocs.pipeline.PassportBackgroundEngine
import com.likhith.auradocs.pipeline.PassportBgPreset
import com.likhith.auradocs.pipeline.PassportCutout
import com.likhith.auradocs.pipeline.PassportPaper
import com.likhith.auradocs.pipeline.PassportPhotoSize
import com.likhith.auradocs.pipeline.PassportSheetLayout
import com.likhith.auradocs.pipeline.PassportSheetPlan
import com.likhith.auradocs.pipeline.SizeUnit
import com.likhith.auradocs.R
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.DocumentLaserScanGraphic
import com.likhith.auradocs.ui.components.FileGlyphKind
import com.likhith.auradocs.ui.components.MiniFileGlyph
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import com.likhith.auradocs.ui.components.WHATSAPP_GREEN
import com.likhith.auradocs.ui.components.WhatsAppIcon
import com.likhith.auradocs.ui.components.appText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class PassportControlTab(val label: String, val icon: ImageVector) {
    ADJUST("Adjust", Icons.Rounded.Tune),
    BRUSH("Erase BG", Icons.Rounded.Brush),
    RETOUCH("Retouch", Icons.Rounded.AutoAwesome),
}

private val MATTE_EMERALD = Color(0xFF16A34A)

/**
 * **Flagship Offline Passport Photo Studio**
 * - Full-res camera capture (`CAMERA` runtime permission + `FileProvider`) & Gallery picker
 * - Hybrid offline BG removal (`1280px` ML Kit Selfie Segmentation + corner-matte fallback)
 * - Right-side floating vertical rail (**`Guide`**, **`Reset`**, **`Compare`**)
 * - **120 Hz GPU pinch-to-zoom & smooth drag** (never restarts `pointerInput` mid-gesture)
 * - **4 crisp live-readout sliders** (`Zoom`, `Brightness`, `Clarity`, `Saturation`)
 * - **`Erase BG` / `Restore` brush** with live cursor + **1-tap `Retouch` presets**
 * - **`2 / 4 / 6 / 8` printable sheet builder** (`4×6"` & `A4`, dashed cut guides, `PDF`, `JPG`, `≤50/200 KB`, `WhatsApp`)
 */
@Composable
fun PassportStudioScreen(
    initialSourcePath: String?,
    onClose: () -> Unit,
    onExportSheetPdf: (portrait: Bitmap, plan: PassportSheetPlan) -> Unit,
    onExportSheetJpg: (portrait: Bitmap, plan: PassportSheetPlan) -> Unit,
    onExportSingleKb: (portrait: Bitmap, maxKb: Int, size: PassportPhotoSize, customW: Int?, customH: Int?) -> Unit,
    onShareWhatsApp: (portrait: Bitmap, plan: PassportSheetPlan) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cutout by remember { mutableStateOf<PassportCutout?>(null) }
    var editableMask by remember { mutableStateOf<FloatArray?>(null) }
    var maskRevision by remember { mutableIntStateOf(0) }
    var segmenting by remember { mutableStateOf(false) }
    var isBlurry by remember { mutableStateOf(false) }
    var cameraNotice by remember { mutableStateOf<String?>(null) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var showTipsDialog by remember { mutableStateOf(false) }
    var showChangeMenu by remember { mutableStateOf(false) }
    var hasExported by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    fun handleBack() {
        if (sourceBitmap != null && !hasExported) showLeaveDialog = true
        else onClose()
    }

    BackHandler(enabled = sourceBitmap != null && !hasExported) {
        showLeaveDialog = true
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text(appText(R.string.passport_leave_title), fontWeight = FontWeight.Bold) },
            text = { Text(appText(R.string.passport_leave_msg), style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(onClick = { showLeaveDialog = false; onClose() }, shape = RoundedCornerShape(10.dp)) {
                    Text(appText(R.string.action_leave), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text(appText(R.string.action_stay)) }
            },
        )
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = BG & Retouch, 1 = Sheet (2/4/6/8)
    var controlTab by remember { mutableStateOf(PassportControlTab.ADJUST) }
    var brushErase by remember { mutableStateOf(true) }

    var bgPreset by remember { mutableStateOf(PassportBgPreset.WHITE) }
    var photoSize by remember { mutableStateOf(PassportPhotoSize.INDIA_35X45) }
    var paper by remember { mutableStateOf(PassportPaper.PHOTO_4X6) }
    var copyCount by remember { mutableIntStateOf(8) }

    // Official Name + Date strip (SSC / Railway / APPSC / TSPSC)
    var addNameDateStrip by remember { mutableStateOf(false) }
    var stripName by remember { mutableStateOf("") }
    var stripDate by remember {
        mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()))
    }
    var customSizeUnit by remember { mutableStateOf(SizeUnit.CM) }
    var customWText by remember { mutableStateOf("3.5") }
    var customHText by remember { mutableStateOf("4.5") }
    var customKbText by remember { mutableStateOf("50") }

    var brightness by remember { mutableFloatStateOf(0f) }
    var clarity by remember { mutableFloatStateOf(0.28f) }
    var saturation by remember { mutableFloatStateOf(1.0f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    var showGuide by remember { mutableStateOf(true) }
    var compareOriginal by remember { mutableStateOf(false) }
    var brushSize by remember { mutableFloatStateOf(0.055f) }
    var brushCursor by remember { mutableStateOf<Offset?>(null) }
    var frameBoxSize by remember { mutableStateOf(IntSize(1, 1)) }

    // Keep latest values readable inside long-lived pointerInput without restarting gestures
    val latestZoom by rememberUpdatedState(zoom)
    val latestPanX by rememberUpdatedState(panX)
    val latestPanY by rememberUpdatedState(panY)
    val latestBrushSize by rememberUpdatedState(brushSize)
    val latestBrushErase by rememberUpdatedState(brushErase)
    val latestMask by rememberUpdatedState(editableMask)

    fun processBitmap(bmp: Bitmap) {
        sourceBitmap = bmp
        cameraNotice = null
        compareOriginal = false
        segmenting = true
        zoom = 1.0f; panX = 0f; panY = 0f
        scope.launch {
            val blurryCheck = withContext(Dispatchers.Default) { PassportBackgroundEngine.isLikelyBlurry(bmp) }
            val result = PassportBackgroundEngine.computeCutout(bmp)
            isBlurry = blurryCheck
            cutout = result
            editableMask = result.cloneMask()
            maskRevision++
            segmenting = false
        }
    }

    LaunchedEffect(initialSourcePath) {
        if (initialSourcePath != null && File(initialSourcePath).exists()) {
            val loaded = withContext(Dispatchers.IO) { decodeWithExif(File(initialSourcePath)) }
            if (loaded != null) processBitmap(loaded)
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { decodeUriWithExif(context, uri) }
                if (loaded != null) processBitmap(loaded)
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success: Boolean ->
        val file = pendingCaptureFile
        if (success && file != null && file.exists()) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { decodeWithExif(file) }
                if (loaded != null) processBitmap(loaded)
                else cameraNotice = "Could not decode captured photo. Please try again."
            }
        }
    }

    fun launchFullResCamera() {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "passport_capture_${System.currentTimeMillis()}.jpg")
            pendingCaptureFile = outFile
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            cameraNotice = "Camera unavailable: ${err.message ?: "unknown error"}"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted: Boolean ->
        if (granted) launchFullResCamera()
        else cameraNotice = "Camera permission is required to take a selfie. You can also pick from Gallery."
    }

    fun requestAndLaunchSelfie() {
        cameraNotice = null
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchFullResCamera()
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Recompute composited portrait cleanly on background thread (debounced for silky sliders)
    var composited by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(cutout, maskRevision, bgPreset, brightness, clarity, saturation) {
        val c = cutout
        val m = editableMask
        if (c != null && m != null) {
            if (maskRevision > 0) delay(28L)
            composited = withContext(Dispatchers.Default) {
                PassportBackgroundEngine.compositeCutout(
                    cutout = c,
                    mask = m,
                    bgPreset = bgPreset,
                    brightness = brightness,
                    clarity = clarity,
                    saturation = saturation,
                )
            }
        } else {
            composited = sourceBitmap
        }
    }

    val displayBitmap = if (compareOriginal && cutout != null) cutout!!.source else composited
    val displayImageBitmap = remember(displayBitmap) { displayBitmap?.asImageBitmap() }
    val sheetPlan = remember(copyCount, photoSize, paper) {
        PassportSheetLayout.computePlan(copyCount, photoSize, paper)
    }

    fun buildFinalPortrait(): Bitmap? {
        val comp = composited ?: return null
        val bg = bgPreset.colorArgb ?: android.graphics.Color.WHITE
        val framed = PassportBackgroundEngine.renderFramedPortrait(comp, photoSize, bg, zoom, panX, panY)
        return if (addNameDateStrip && (stripName.isNotBlank() || stripDate.isNotBlank())) {
            PassportBackgroundEngine.applyNameDateStrip(framed, stripName, stripDate)
        } else {
            framed
        }
    }

    if (showTipsDialog) {
        AlertDialog(
            onDismissRequest = { showTipsDialog = false },
            title = { Text("Passport Photo Guide", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Face centered inside the green oval; eyes aligned with the dashed horizontal line.", style = MaterialTheme.typography.bodySmall)
                    Text("• Keep a neutral expression, ears visible, and avoid harsh side shadows or glasses glare.", style = MaterialTheme.typography.bodySmall)
                    Text("• Use Pure White for India Passport, US Visa & Schengen; Sky/Studio Blue for college/exam IDs.", style = MaterialTheme.typography.bodySmall)
                    Text("• Use Erase BG / Restore brush to polish hair edges or collars, and Compare to check the original.", style = MaterialTheme.typography.bodySmall)
                    Text("• Print 4×6\" sheets at 100% scale (no fit-to-page) for exact physical millimeter size.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showTipsDialog = false }) { Text("Got it") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        // ── Top Header ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { handleBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(appText(R.string.ps_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = scheme.onBackground)
                Text(
                    when {
                        segmenting -> "Removing background offline..."
                        cutout?.usedMlKit == true -> "Hybrid AI Cutout · ${photoSize.label} · 1280px"
                        cutout != null -> "Color Matte Fallback · Refine with brush"
                        else -> "Selfie or photo → 2, 4, 6 or 8 copies"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cutout?.usedMlKit == true) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { showTipsDialog = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Passport tips", tint = scheme.onSurfaceVariant, modifier = Modifier.size(21.dp))
            }
            if (sourceBitmap != null) {
                Spacer(Modifier.width(4.dp))
                Box {
                    OutlinedButton(
                        onClick = { showChangeMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.38f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Text("Change", style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = showChangeMenu, onDismissRequest = { showChangeMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Take Selfie") },
                            leadingIcon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
                            onClick = { showChangeMenu = false; requestAndLaunchSelfie() },
                        )
                        DropdownMenuItem(
                            text = { Text("Pick from Gallery") },
                            leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                            onClick = {
                                showChangeMenu = false
                                galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        )
                    }
                }
            }
        }

        if (sourceBitmap == null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AuraHairlineCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(OFFLINE_DOT_GREEN.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = OFFLINE_DOT_GREEN, modifier = Modifier.size(32.dp))
                        }
                        Text("Offline Passport & ID Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(
                            "Take a full-res selfie or pick any normal photo — remove the background offline, switch to plain White / Blue, boost clarity, and print 2, 4, 6, or 8 copies.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        if (cameraNotice != null) {
                            Text(
                                cameraNotice!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF59E0B),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { requestAndLaunchSelfie() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(appText(R.string.ps_take_selfie), fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(appText(R.string.ps_gallery), maxLines = 1)
                            }
                        }
                        Text(
                            "White · Sky Blue · Studio Blue · India 35×45 mm · US 2×2\" · Stamp · ≤50 KB",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            return@Column
        }

        // ── Stepper Pills (Matte Emerald Discipline) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PAGE_GUTTER, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PassportStepperPill(
                icon = Icons.Rounded.PersonOutline,
                label = appText(R.string.ps_tab_bg),
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                modifier = Modifier.weight(1f),
            )
            PassportStepperPill(
                icon = Icons.Rounded.GridView,
                label = "${appText(R.string.ps_tab_sheet)} (${copyCount}×)",
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                modifier = Modifier.weight(1f),
            )
        }

        if (isBlurry && !segmenting) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                border = BorderStroke(0.6.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 2.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(15.dp))
                    Text(
                        "Photo looks slightly soft — boost Clarity or retake in brighter light.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurface,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (activeTab == 0) {
                // ── Canvas + Floating Vertical Right Tool Rail (Guide · Reset · Compare) ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(312.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surfaceContainerLow)
                        .border(0.75.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                ) {
                    val aspect = photoSize.widthMm / photoSize.heightMm
                    val brushActive = controlTab == PassportControlTab.BRUSH && !compareOriginal
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(end = 52.dp, start = 12.dp, top = 12.dp, bottom = 12.dp)
                            .height(288.dp)
                            .aspectRatio(aspect)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(bgPreset.colorArgb ?: android.graphics.Color.WHITE))
                            .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .onSizeChanged { frameBoxSize = it }
                            // Stable pointerInput keys = silky 120Hz dragging & pinch-to-zoom!
                            .pointerInput(brushActive, cutout) {
                                if (!brushActive) {
                                    detectTransformGestures { _, pan, gestureZoom, _ ->
                                        zoom = (latestZoom * gestureZoom).coerceIn(0.8f, 3.0f)
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        panX = (latestPanX + pan.x / w).coerceIn(-0.75f, 0.75f)
                                        panY = (latestPanY + pan.y / h).coerceIn(-0.75f, 0.75f)
                                    }
                                } else {
                                    detectDragGestures(
                                        onDragStart = { pos -> brushCursor = pos },
                                        onDragEnd = { brushCursor = null },
                                        onDragCancel = { brushCursor = null },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            brushCursor = change.position
                                            val c = cutout ?: return@detectDragGestures
                                            val m = latestMask ?: return@detectDragGestures
                                            val z = latestZoom
                                            val px = latestPanX
                                            val py = latestPanY
                                            val baseScale = maxOf(
                                                size.width.toFloat() / c.width,
                                                size.height.toFloat() / c.height,
                                            )
                                            val totalScale = baseScale * z
                                            val drawW = c.width * totalScale
                                            val drawH = c.height * totalScale
                                            val left = (size.width - drawW) / 2f + px * size.width
                                            val top = (size.height - drawH) / 2f + py * size.height
                                            val nx = ((change.position.x - left) / drawW).coerceIn(0f, 1f)
                                            val ny = ((change.position.y - top) / drawH).coerceIn(0f, 1f)
                                            PassportBackgroundEngine.paintMaskStroke(
                                                mask = m,
                                                width = c.width,
                                                height = c.height,
                                                normX = nx,
                                                normY = ny,
                                                radiusFrac = latestBrushSize / z.coerceAtLeast(1f),
                                                erase = latestBrushErase,
                                            )
                                            maskRevision++
                                        },
                                    )
                                }
                            },
                    ) {
                        if (displayImageBitmap != null) {
                            Image(
                                bitmap = displayImageBitmap,
                                contentDescription = if (compareOriginal) "Original" else "Passport preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                        translationX = panX * frameBoxSize.width
                                        translationY = panY * frameBoxSize.height
                                    },
                            )
                        }
                        if (showGuide || brushCursor != null) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (showGuide && !compareOriginal) {
                                    val dash = Stroke(
                                        width = 1.4.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f)),
                                    )
                                    drawOval(
                                        color = OFFLINE_DOT_GREEN.copy(alpha = 0.85f),
                                        topLeft = Offset(size.width * 0.22f, size.height * 0.13f),
                                        size = Size(size.width * 0.56f, size.height * 0.62f),
                                        style = dash,
                                    )
                                    drawLine(
                                        color = OFFLINE_DOT_GREEN.copy(alpha = 0.55f),
                                        start = Offset(0f, size.height * 0.42f),
                                        end = Offset(size.width, size.height * 0.42f),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                                    )
                                }
                                brushCursor?.let { pos ->
                                    val r = (brushSize * minOf(size.width, size.height)).coerceAtLeast(10f)
                                    drawCircle(
                                        color = if (brushErase) Color(0xFFEF4444) else OFFLINE_DOT_GREEN,
                                        radius = r,
                                        center = pos,
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            }
                        }
                        if (compareOriginal) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                            ) {
                                Text(
                                    "ORIGINAL",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (segmenting) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    DocumentLaserScanGraphic(modifier = Modifier.size(width = 48.dp, height = 58.dp))
                                    Text(
                                        appText(R.string.processing_default),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    // Right-side Floating Vertical Rail (Guide · Reset · Compare)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CanvasRailButton(
                            icon = Icons.Rounded.CenterFocusStrong,
                            label = "Guide",
                            active = showGuide,
                            onClick = { showGuide = !showGuide },
                        )
                        CanvasRailButton(
                            icon = Icons.Rounded.RestartAlt,
                            label = "Reset",
                            active = false,
                            onClick = {
                                zoom = 1f; panX = 0f; panY = 0f
                            },
                        )
                        CanvasRailButton(
                            icon = Icons.Rounded.Compare,
                            label = "Compare",
                            active = compareOriginal,
                            onClick = { compareOriginal = !compareOriginal },
                        )
                    }
                }

                // ── Background Swatches Card ──
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, scheme.outline.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(18.dp))
                            Text(appText(R.string.ps_background), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PassportBgPreset.entries.forEach { preset ->
                                val selected = bgPreset == preset
                                val lightBg = preset == PassportBgPreset.WHITE ||
                                    preset == PassportBgPreset.OFF_WHITE ||
                                    preset == PassportBgPreset.CREAM ||
                                    preset == PassportBgPreset.SKY_BLUE
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { bgPreset = preset; compareOriginal = false }
                                        .padding(horizontal = 2.dp, vertical = 2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (preset.colorArgb != null) Color(preset.colorArgb)
                                                else scheme.surfaceContainerHighest,
                                            )
                                            .border(
                                                if (selected) 2.2.dp else 1.dp,
                                                if (selected) OFFLINE_DOT_GREEN else scheme.outline.copy(alpha = 0.4f),
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = if (lightBg) Color(0xFF0F172A) else Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        } else if (preset == PassportBgPreset.ORIGINAL) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // ── 3-Tab Controls Card (Adjust · Erase BG · Retouch) ──
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, scheme.outline.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PassportControlTab.entries.forEach { tab ->
                                val selected = controlTab == tab
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.14f) else scheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        if (selected) 1.dp else 0.7.dp,
                                        if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.75f) else scheme.outline.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { controlTab = tab },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            tab.icon,
                                            contentDescription = null,
                                            tint = if (selected) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        when (controlTab) {
                            PassportControlTab.ADJUST -> {
                                PassportReadoutSlider(
                                    label = "Zoom",
                                    value = zoom,
                                    range = 0.8f..3.0f,
                                    readout = "${(zoom * 100).roundToInt()}%",
                                    onValueChange = { zoom = it },
                                )
                                PassportReadoutSlider(
                                    label = "Brightness",
                                    value = brightness,
                                    range = -30f..45f,
                                    readout = signedInt(brightness.roundToInt()),
                                    onValueChange = { brightness = it },
                                )
                                PassportReadoutSlider(
                                    label = "Clarity",
                                    value = clarity,
                                    range = 0f..1f,
                                    readout = "${if (clarity > 0.005f) "+" else ""}${(clarity * 100).roundToInt()}%",
                                    onValueChange = { clarity = it },
                                )
                                PassportReadoutSlider(
                                    label = "Saturation",
                                    value = saturation,
                                    range = 0.5f..1.5f,
                                    readout = signedInt(((saturation - 1f) * 100f).roundToInt()),
                                    onValueChange = { saturation = it },
                                )
                            }
                            PassportControlTab.BRUSH -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AuraModePill("Erase BG", selected = brushErase, onClick = { brushErase = true }, modifier = Modifier.weight(1f))
                                    AuraModePill("Restore", selected = !brushErase, onClick = { brushErase = false }, modifier = Modifier.weight(1f))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Brush", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(68.dp))
                                    Slider(
                                        value = brushSize,
                                        onValueChange = { brushSize = it },
                                        valueRange = 0.02f..0.12f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = OFFLINE_DOT_GREEN,
                                            inactiveTrackColor = scheme.surfaceContainerHighest,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            cutout?.let {
                                                editableMask = it.cloneMask()
                                                maskRevision++
                                            }
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Reset mask", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    "Drag directly on the photo above to ${if (brushErase) "erase leftover background" else "restore hair, ears or collar"}.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            PassportControlTab.RETOUCH -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    RetouchPresetChip("Auto Passport", Modifier.weight(1f)) {
                                        brightness = 10f; clarity = 0.35f; saturation = 1.04f
                                    }
                                    RetouchPresetChip("Studio Crisp", Modifier.weight(1f)) {
                                        brightness = 6f; clarity = 0.55f; saturation = 1.08f
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    RetouchPresetChip("Soft Natural", Modifier.weight(1f)) {
                                        brightness = 14f; clarity = 0.14f; saturation = 0.96f
                                    }
                                    RetouchPresetChip("Reset All", Modifier.weight(1f)) {
                                        brightness = 0f; clarity = 0f; saturation = 1.0f; zoom = 1f; panX = 0f; panY = 0f
                                    }
                                }
                                Text(
                                    "Faithful tonal & edge tuning only — never alters your real facial features.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                // ── TAB 2: Live Printable Sheet Preview (2, 4, 6, 8 copies) ──
                val previewPortrait = remember(composited, photoSize, bgPreset, zoom, panX, panY, addNameDateStrip, stripName, stripDate) {
                    buildFinalPortrait()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(276.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surfaceContainerLow)
                        .border(0.75.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val paperAspect = sheetPlan.paperWidthMm / sheetPlan.paperHeightMm
                    if (previewPortrait != null) {
                        val imgBmp = remember(previewPortrait) { previewPortrait.asImageBitmap() }
                        Canvas(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxHeight()
                                .aspectRatio(paperAspect)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White),
                        ) {
                            drawRect(Color.White)
                            val sx = size.width / sheetPlan.paperWidthMm
                            val sy = size.height / sheetPlan.paperHeightMm
                            val dash = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
                            for (slot in sheetPlan.slots) {
                                val dx = (slot.xMm * sx).roundToInt()
                                val dy = (slot.yMm * sy).roundToInt()
                                val dw = (slot.widthMm * sx).roundToInt().coerceAtLeast(1)
                                val dh = (slot.heightMm * sy).roundToInt().coerceAtLeast(1)
                                drawImage(imgBmp, dstOffset = IntOffset(dx, dy), dstSize = IntSize(dw, dh))
                                drawRect(Color(0xFF94A3B8), Offset(dx.toFloat(), dy.toFloat()), Size(dw.toFloat(), dh.toFloat()), style = dash)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scheme.background.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                    ) {
                        Text(
                            "${sheetPlan.slots.size} copies · ${sheetPlan.photoWidthMm.roundToInt()}×${sheetPlan.photoHeightMm.roundToInt()} mm",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onBackground,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                AuraHairlineCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(appText(R.string.ps_copies), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PassportSheetLayout.ALLOWED_COUNTS.forEach { n ->
                                AuraModePill(
                                    label = "$n Copies",
                                    selected = copyCount == n,
                                    onClick = { copyCount = n },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                AuraHairlineCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(appText(R.string.ps_size_paper), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PassportPhotoSize.entries.forEach { sz ->
                                AuraModePill(
                                    label = sz.label,
                                    selected = photoSize == sz,
                                    onClick = { photoSize = sz },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PassportPaper.entries.forEach { p ->
                                AuraModePill(
                                    label = p.label,
                                    selected = paper == p,
                                    onClick = { paper = p },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                AuraHairlineCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(appText(R.string.ps_name_date), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                                Text("For SSC, Railway & state exam forms", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            }
                            Switch(checked = addNameDateStrip, onCheckedChange = { addNameDateStrip = it })
                        }
                        if (addNameDateStrip) {
                            OutlinedTextField(
                                value = stripName,
                                onValueChange = { stripName = it.take(30) },
                                label = { Text("Full Name (e.g. K. LIKHITH)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = stripDate,
                                onValueChange = { stripDate = it.take(14) },
                                label = { Text("Date of Photo (DD/MM/YYYY)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                AuraHairlineCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Single Portal Upload (Online Forms)", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { buildFinalPortrait()?.let { hasExported = true; onExportSingleKb(it, 50, photoSize, null, null) } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Save ≤ 50 KB", maxLines = 1) }
                            OutlinedButton(
                                onClick = { buildFinalPortrait()?.let { hasExported = true; onExportSingleKb(it, 200, photoSize, null, null) } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Save ≤ 200 KB", maxLines = 1) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            SizeUnit.entries.forEach { u ->
                                AuraModePill(
                                    label = u.label,
                                    selected = customSizeUnit == u,
                                    onClick = {
                                        customSizeUnit = u
                                        if (u == SizeUnit.CM) { customWText = "3.5"; customHText = "4.5" }
                                        else { customWText = "240"; customHText = "320" }
                                    },
                                )
                            }
                            OutlinedTextField(
                                value = customWText,
                                onValueChange = { s -> customWText = s.filter { it.isDigit() || it == '.' }.take(5) },
                                label = { Text("W") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = customHText,
                                onValueChange = { s -> customHText = s.filter { it.isDigit() || it == '.' }.take(5) },
                                label = { Text("H") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = customKbText,
                                onValueChange = { s -> customKbText = s.filter(Char::isDigit).take(4) },
                                label = { Text("KB") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        val (cw, ch) = CustomSizeMath.resolvePx(
                            customWText.toFloatOrNull() ?: 240f,
                            customHText.toFloatOrNull() ?: 320f,
                            customSizeUnit,
                            dpi = 300,
                        )
                        val ckb = customKbText.toIntOrNull()?.coerceIn(10, 5000) ?: 50
                        Button(
                            onClick = { buildFinalPortrait()?.let { hasExported = true; onExportSingleKb(it, ckb, photoSize, cw, ch) } },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Save Custom ${cw}×${ch} px ≤ $ckb KB", maxLines = 1, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        // ── Bottom 3-Button Export Dock ──
        Surface(
            color = scheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { buildFinalPortrait()?.let { hasExported = true; onShareWhatsApp(it, sheetPlan) } },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.heightIn(min = 46.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    WhatsAppIcon(tint = WHATSAPP_GREEN, modifier = Modifier.size(19.dp))
                }
                OutlinedButton(
                    onClick = { buildFinalPortrait()?.let { hasExported = true; onExportSheetJpg(it, sheetPlan) } },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(0.95f).heightIn(min = 46.dp),
                ) {
                    MiniFileGlyph(kind = FileGlyphKind.IMAGE, size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("JPG (${copyCount}×)", maxLines = 1, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                }
                Button(
                    onClick = { buildFinalPortrait()?.let { hasExported = true; onExportSheetPdf(it, sheetPlan) } },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MATTE_EMERALD, contentColor = Color.White),
                    modifier = Modifier.weight(1.05f).heightIn(min = 46.dp),
                ) {
                    MiniFileGlyph(kind = FileGlyphKind.PDF, size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("PDF (${copyCount}×)", maxLines = 1, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PassportStepperPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.14f) else scheme.surfaceContainer,
        border = BorderStroke(
            if (selected) 1.dp else 0.7.dp,
            if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.75f) else scheme.outline.copy(alpha = 0.28f),
        ),
        modifier = modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CanvasRailButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) OFFLINE_DOT_GREEN.copy(alpha = 0.16f) else scheme.surfaceContainer,
        border = BorderStroke(
            0.75.dp,
            if (active) OFFLINE_DOT_GREEN.copy(alpha = 0.75f) else scheme.outline.copy(alpha = 0.28f),
        ),
        modifier = Modifier
            .size(width = 50.dp, height = 50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) OFFLINE_DOT_GREEN else scheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                label,
                fontSize = 8.5.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PassportReadoutSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    onValueChange: (Float) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.width(68.dp),
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = OFFLINE_DOT_GREEN,
                inactiveTrackColor = scheme.surfaceContainerHighest,
            ),
            modifier = Modifier.weight(1f).height(28.dp),
        )
        Text(
            text = readout,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = OFFLINE_DOT_GREEN,
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp),
        )
    }
}

@Composable
private fun RetouchPresetChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, scheme.outline.copy(alpha = 0.34f)),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        modifier = modifier,
    ) {
        Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
    }
}

private fun signedInt(v: Int): String = if (v > 0) "+$v" else "$v"

private fun decodeWithExif(file: File): Bitmap? {
    val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
    val orient = runCatching {
        ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return rotateForExif(raw, orient)
}

private fun decodeUriWithExif(context: android.content.Context, uri: Uri): Bitmap? {
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val orient = runCatching {
        ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return rotateForExif(raw, orient)
}

private fun rotateForExif(bmp: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        else -> return bmp
    }
    return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
}
