package com.likhith.auradocs.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.likhith.auradocs.pipeline.PassportBackgroundEngine
import com.likhith.auradocs.pipeline.PassportBgPreset
import com.likhith.auradocs.pipeline.PassportCutout
import com.likhith.auradocs.pipeline.PassportPaper
import com.likhith.auradocs.pipeline.PassportPhotoSize
import com.likhith.auradocs.pipeline.PassportSheetLayout
import com.likhith.auradocs.pipeline.PassportSheetPlan
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.FileGlyphKind
import com.likhith.auradocs.ui.components.MiniFileGlyph
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import com.likhith.auradocs.ui.components.WHATSAPP_GREEN
import com.likhith.auradocs.ui.components.WhatsAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private enum class PassportTouchMode(val label: String) {
    PAN("Move / Pinch"),
    ERASE("Erase BG"),
    RESTORE("Restore"),
}

/**
 * **Offline Passport Photo Studio** — Beats Photoshop & online portals on your phone:
 * - **Full-res Selfie capture** (runtime `CAMERA` permission + `FileProvider` `TakePicture`, zero crash!)
 * - **Hybrid BG Removal:** bundled ML Kit Selfie Segmentation (`1280px` offline neural mask) +
 *   pure-Kotlin corner-matte fallback + hair-edge color-spill cleanup
 * - **GPU-accelerated 120 Hz pinch-to-zoom & smooth drag** (never restarts `pointerInput` mid-gesture!)
 * - **Faithful Clarity / Unsharp Mask** + **Face Brightness Lift** + **honest Blur warning**
 * - **Manual Touch-Up Brush (`Erase BG` / `Restore`)** + plain White / Sky Blue / Studio Blue backgrounds
 * - **Generate `2`, `4`, `6`, or `8` copies** on **4×6"** or **A4** with dashed cut guides
 */
@Composable
fun PassportStudioScreen(
    initialSourcePath: String?,
    onClose: () -> Unit,
    onExportSheetPdf: (portrait: Bitmap, plan: PassportSheetPlan) -> Unit,
    onExportSheetJpg: (portrait: Bitmap, plan: PassportSheetPlan) -> Unit,
    onExportSingleKb: (portrait: Bitmap, maxKb: Int, size: PassportPhotoSize) -> Unit,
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

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Edit & BG, 1 = Print Sheet (2/4/6/8)
    var bgPreset by remember { mutableStateOf(PassportBgPreset.WHITE) }
    var photoSize by remember { mutableStateOf(PassportPhotoSize.INDIA_35X45) }
    var paper by remember { mutableStateOf(PassportPaper.PHOTO_4X6) }
    var copyCount by remember { mutableIntStateOf(8) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var clarity by remember { mutableFloatStateOf(0.28f) } // Gentle faithful default clarity boost
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var showGuide by remember { mutableStateOf(true) }
    var touchMode by remember { mutableStateOf(PassportTouchMode.PAN) }
    var brushSize by remember { mutableFloatStateOf(0.055f) }
    var brushCursor by remember { mutableStateOf<Offset?>(null) }
    var frameBoxSize by remember { mutableStateOf(IntSize(1, 1)) }

    // Keep latest values readable inside long-lived pointerInput without restarting gestures!
    val latestZoom by rememberUpdatedState(zoom)
    val latestPanX by rememberUpdatedState(panX)
    val latestPanY by rememberUpdatedState(panY)
    val latestBrushSize by rememberUpdatedState(brushSize)
    val latestMask by rememberUpdatedState(editableMask)

    fun processBitmap(bmp: Bitmap) {
        sourceBitmap = bmp
        cameraNotice = null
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

    // Auto-load initial scan page if opened from Document Editor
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

    // Full-resolution camera capture into cacheDir/exports (matches res/xml/file_paths.xml!)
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
        if (granted) {
            launchFullResCamera()
        } else {
            cameraNotice = "Camera permission is required to take a selfie. You can also pick from Gallery."
        }
    }

    fun requestAndLaunchSelfie() {
        cameraNotice = null
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchFullResCamera()
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Recompute composited portrait cleanly on background thread (debounced for silky sliders!)
    var composited by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(cutout, maskRevision, bgPreset, brightness, clarity) {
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
                )
            }
        } else {
            composited = sourceBitmap
        }
    }

    val compositedImageBitmap = remember(composited) { composited?.asImageBitmap() }
    val sheetPlan = remember(copyCount, photoSize, paper) {
        PassportSheetLayout.computePlan(copyCount, photoSize, paper)
    }

    fun buildFinalPortrait(): Bitmap? {
        val comp = composited ?: return null
        val bg = bgPreset.colorArgb ?: android.graphics.Color.WHITE
        return PassportBackgroundEngine.renderFramedPortrait(comp, photoSize, bg, zoom, panX, panY)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Passport Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onBackground)
                Text(
                    when {
                        segmenting -> "Removing background offline..."
                        cutout?.usedMlKit == true -> "Hybrid AI Cutout · ${photoSize.label} · 1280px"
                        cutout != null -> "Color Matte Fallback · Use brush to refine"
                        else -> "Full-res selfie or photo → 2, 4, 6 or 8 copies"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cutout?.usedMlKit == true) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant,
                )
            }
            if (sourceBitmap != null) {
                OutlinedButton(
                    onClick = { galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) { Text("Change", style = MaterialTheme.typography.labelMedium) }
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
                                Text("Take Selfie", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Gallery", maxLines = 1)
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

        // Mode switcher pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PAGE_GUTTER, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AuraModePill(
                label = "1. BG & Retouch",
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                modifier = Modifier.weight(1f),
            )
            AuraModePill(
                label = "2. Sheet (${copyCount}x)",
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
                .padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (activeTab == 0) {
                // Buttery 120Hz GPU-accelerated Live Passport Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(324.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surfaceContainerLow)
                        .border(0.8.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val aspect = photoSize.widthMm / photoSize.heightMm
                    Box(
                        modifier = Modifier
                            .padding(14.dp)
                            .height(296.dp)
                            .aspectRatio(aspect)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(bgPreset.colorArgb ?: android.graphics.Color.WHITE))
                            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .onSizeChanged { frameBoxSize = it }
                            // IMPORTANT: Never key pointerInput on zoom/pan/brushSize — keeps dragging 100% lag-free!
                            .pointerInput(touchMode, cutout) {
                                if (touchMode == PassportTouchMode.PAN) {
                                    detectTransformGestures { _, pan, gestureZoom, _ ->
                                        val nextZoom = (latestZoom * gestureZoom).coerceIn(0.8f, 3.0f)
                                        zoom = nextZoom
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
                                                erase = touchMode == PassportTouchMode.ERASE,
                                            )
                                            maskRevision++
                                        },
                                    )
                                }
                            },
                    ) {
                        if (compositedImageBitmap != null) {
                            Image(
                                bitmap = compositedImageBitmap,
                                contentDescription = "Passport preview",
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
                                if (showGuide) {
                                    val dash = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f)),
                                    )
                                    drawOval(
                                        color = OFFLINE_DOT_GREEN.copy(alpha = 0.85f),
                                        topLeft = Offset(size.width * 0.22f, size.height * 0.13f),
                                        size = Size(size.width * 0.56f, size.height * 0.62f),
                                        style = dash,
                                    )
                                    drawLine(
                                        color = OFFLINE_DOT_GREEN.copy(alpha = 0.6f),
                                        start = Offset(0f, size.height * 0.42f),
                                        end = Offset(size.width, size.height * 0.42f),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                                    )
                                }
                                brushCursor?.let { pos ->
                                    val r = (brushSize * minOf(size.width, size.height)).coerceAtLeast(10f)
                                    drawCircle(
                                        color = if (touchMode == PassportTouchMode.ERASE) Color(0xFFEF4444) else OFFLINE_DOT_GREEN,
                                        radius = r,
                                        center = pos,
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            }
                        }
                        if (segmenting) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = OFFLINE_DOT_GREEN)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scheme.background.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { showGuide = !showGuide },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(13.dp), tint = if (showGuide) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant)
                            Text("Guide", style = MaterialTheme.typography.labelSmall, color = scheme.onBackground)
                        }
                    }
                }

                // Plain Passport Background Swatches
                AuraHairlineCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Plain Passport Background", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PassportBgPreset.entries.forEach { preset ->
                                val selected = bgPreset == preset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { bgPreset = preset }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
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
                                                if (selected) 2.5.dp else 1.dp,
                                                if (selected) OFFLINE_DOT_GREEN else scheme.outline.copy(alpha = 0.45f),
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = if (preset == PassportBgPreset.WHITE || preset == PassportBgPreset.OFF_WHITE || preset == PassportBgPreset.CREAM || preset == PassportBgPreset.SKY_BLUE) Color(0xFF0F172A) else Color.White,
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
                                        color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Touch Mode + Zoom / Light / Clarity (faithful offline sharpening!)
                AuraHairlineCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PassportTouchMode.entries.forEach { mode ->
                                AuraModePill(
                                    label = mode.label,
                                    selected = touchMode == mode,
                                    onClick = { touchMode = mode },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (touchMode == PassportTouchMode.PAN) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Zoom", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(52.dp))
                                Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 0.8f..3.0f, modifier = Modifier.weight(1f))
                                IconButton(onClick = { zoom = 1f; panX = 0f; panY = 0f }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset frame", modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Light", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(52.dp))
                                Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -30f..45f, modifier = Modifier.weight(1f))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Clarity", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(52.dp))
                                Slider(value = clarity, onValueChange = { clarity = it }, valueRange = 0f..1f, modifier = Modifier.weight(1f))
                                Text(
                                    "${(clarity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OFFLINE_DOT_GREEN,
                                    modifier = Modifier.width(34.dp),
                                    textAlign = TextAlign.End,
                                )
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Brush", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(52.dp))
                                Slider(value = brushSize, onValueChange = { brushSize = it }, valueRange = 0.02f..0.12f, modifier = Modifier.weight(1f))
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
                        }
                    }
                }
            } else {
                // TAB 2: Live Printable Sheet Preview (2, 4, 6, 8 copies!)
                val previewPortrait = remember(composited, photoSize, bgPreset, zoom, panX, panY) {
                    buildFinalPortrait()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surfaceContainerLow)
                        .border(0.8.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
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
                        Text("Number of Copies", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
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
                        Text("Photo Size & Paper", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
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
                        Text("Single Portal Upload (Online Forms)", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { buildFinalPortrait()?.let { onExportSingleKb(it, 50, photoSize) } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Save ≤ 50 KB", maxLines = 1) }
                            OutlinedButton(
                                onClick = { buildFinalPortrait()?.let { onExportSingleKb(it, 200, photoSize) } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Save ≤ 200 KB", maxLines = 1) }
                        }
                    }
                }
            }
        }

        // Bottom Export Action Bar
        Surface(
            color = scheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { buildFinalPortrait()?.let { onShareWhatsApp(it, sheetPlan) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 46.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    WhatsAppIcon(tint = WHATSAPP_GREEN, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = { buildFinalPortrait()?.let { onExportSheetJpg(it, sheetPlan) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.9f).heightIn(min = 46.dp),
                ) {
                    MiniFileGlyph(kind = FileGlyphKind.IMAGE, size = 18.dp)
                    Spacer(Modifier.width(5.dp))
                    Text("JPG ${copyCount}x", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { buildFinalPortrait()?.let { onExportSheetPdf(it, sheetPlan) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.1f).heightIn(min = 46.dp),
                ) {
                    MiniFileGlyph(kind = FileGlyphKind.PDF, size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("PDF ${copyCount}x", maxLines = 1, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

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
