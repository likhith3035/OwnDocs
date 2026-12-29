package com.likhith.auradocs.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.likhith.auradocs.data.CropQuad
import com.likhith.auradocs.engine.FallbackQuadDetector
import kotlin.math.abs
import java.util.concurrent.Executors
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.ui.components.AuraModePill
import java.io.File

enum class CameraGuideMode(val label: String) {
    DOCUMENT("Doc Frame"),
    ID_CARD("ID Card"),
    PASSPORT("Passport Oval"),
    NONE("Free"),
}

/**
 * Built-in **Play-Services-free CameraX Studio Viewfinder** with live framing guides:
 * - Document corner brackets
 * - ISO 7810 ID Card guide (`85.6 × 54 mm` ratio)
 * - Passport head-oval alignment guide (`35 × 45 mm`)
 * Supports multi-page capture, torch, grid, and front/back camera flip.
 */
@Composable
fun CameraXStudioScreen(
    initialMode: DocMode,
    onCancel: () -> Unit,
    onCaptured: (List<Uri>) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }
    LaunchedEffect(Unit) {
        if (!hasPermission) permLauncher.launch(Manifest.permission.CAMERA)
    }

    var guide by remember {
        mutableStateOf(
            when (initialMode) {
                DocMode.ID_CARD -> CameraGuideMode.ID_CARD
                DocMode.PORTAL_MEDIA -> CameraGuideMode.PASSPORT
                else -> CameraGuideMode.DOCUMENT
            },
        )
    }
    var torchOn by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var useFront by remember { mutableStateOf(false) }
    var autoCapture by remember { mutableStateOf(false) }
    var liveQuad by remember { mutableStateOf<CropQuad?>(null) }
    var steadyFrames by remember { mutableStateOf(0) }
    var lastAnalyzeMs by remember { mutableStateOf(0L) }
    var lastAutoShotMs by remember { mutableStateOf(0L) }
    val capturedUris = remember { mutableStateListOf<Uri>() }
    var capturing by remember { mutableStateOf(false) }
    val analyzerExec = remember { Executors.newSingleThreadExecutor() }

    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
    }
    val previewView = remember { PreviewView(context) }

    fun fireShutter() {
        if (!hasPermission || capturing) return
        capturing = true
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val outFile = File(context.cacheDir, "camx_${System.currentTimeMillis()}.jpg")
        val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
        imageCapture.takePicture(
            opts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    capturing = false
                    steadyFrames = 0
                    capturedUris.add(Uri.fromFile(outFile))
                }
                override fun onError(exception: ImageCaptureException) {
                    capturing = false
                }
            },
        )
    }

    DisposableEffect(hasPermission, useFront, torchOn, autoCapture, guide) {
        if (!hasPermission) return@DisposableEffect onDispose {}
        val future = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val provider = future.get()
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build().apply {
                        setAnalyzer(analyzerExec) { proxy ->
                            val now = System.currentTimeMillis()
                            if (guide == CameraGuideMode.DOCUMENT && !useFront && now - lastAnalyzeMs > 280L) {
                                lastAnalyzeMs = now
                                runCatching {
                                    val bmp = proxy.toBitmap()
                                    val detected = FallbackQuadDetector.detectSafeQuad(bmp, safeMarginFraction = 0.01f)
                                    bmp.recycle()
                                    if (!detected.isFullFrame()) {
                                        val prev = liveQuad
                                        val steady = prev != null &&
                                            abs(detected.topLeft.x - prev.topLeft.x) < 0.03f &&
                                            abs(detected.topLeft.y - prev.topLeft.y) < 0.03f &&
                                            abs(detected.bottomRight.x - prev.bottomRight.x) < 0.03f
                                        liveQuad = detected
                                        steadyFrames = if (steady) steadyFrames + 1 else 1
                                        if (autoCapture && steadyFrames >= 3 && now - lastAutoShotMs > 2200L && !capturing) {
                                            lastAutoShotMs = now
                                            ContextCompat.getMainExecutor(context).execute { fireShutter() }
                                        }
                                    } else {
                                        liveQuad = null
                                        steadyFrames = 0
                                    }
                                }
                            }
                            proxy.close()
                        }
                    }
                provider.unbindAll()
                val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture, analysis)
                if (cam.cameraInfo.hasFlashUnit()) {
                    cam.cameraControl.enableTorch(torchOn && !useFront)
                }
            }
        }
        future.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { future.get().unbindAll() }
            runCatching { analyzerExec.shutdown() }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            // Crisp live framing guide overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (showGrid) {
                    val gp = Color.White.copy(alpha = 0.22f)
                    drawLine(gp, Offset(w / 3f, 0f), Offset(w / 3f, h), 1f)
                    drawLine(gp, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), 1f)
                    drawLine(gp, Offset(0f, h / 3f), Offset(w, h / 3f), 1f)
                    drawLine(gp, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), 1f)
                }

                val stroke = Stroke(width = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
                when (guide) {
                    CameraGuideMode.DOCUMENT -> {
                        val q = liveQuad
                        if (q != null) {
                            val poly = androidx.compose.ui.graphics.Path().apply {
                                moveTo(q.topLeft.x * w, q.topLeft.y * h)
                                lineTo(q.topRight.x * w, q.topRight.y * h)
                                lineTo(q.bottomRight.x * w, q.bottomRight.y * h)
                                lineTo(q.bottomLeft.x * w, q.bottomLeft.y * h)
                                close()
                            }
                            drawPath(poly, color = Color(0x2822C55E))
                            drawPath(poly, color = Color(0xFF22C55E), style = Stroke(width = 3.dp.toPx()))
                        } else {
                            val padX = w * 0.08f
                            val padY = h * 0.17f
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.85f),
                                topLeft = Offset(padX, padY),
                                size = Size(w - padX * 2f, h - padY * 2f),
                                cornerRadius = CornerRadius(24f, 24f),
                                style = Stroke(width = 2.5.dp.toPx()),
                            )
                        }
                    }
                    CameraGuideMode.ID_CARD -> {
                        val cw = w * 0.84f
                        val ch = cw * (54f / 85.6f)
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.92f),
                            topLeft = Offset((w - cw) / 2f, (h - ch) / 2f),
                            size = Size(cw, ch),
                            cornerRadius = CornerRadius(28f, 28f),
                            style = stroke,
                        )
                    }
                    CameraGuideMode.PASSPORT -> {
                        val bw = w * 0.68f
                        val bh = bw * (45f / 35f)
                        val left = (w - bw) / 2f
                        val top = (h - bh) / 2f
                        drawRect(Color.White.copy(alpha = 0.85f), Offset(left, top), Size(bw, bh), style = Stroke(width = 2.dp.toPx()))
                        drawOval(
                            color = Color.White.copy(alpha = 0.85f),
                            topLeft = Offset(left + bw * 0.2f, top + bh * 0.14f),
                            size = Size(bw * 0.6f, bh * 0.56f),
                            style = stroke,
                        )
                    }
                    CameraGuideMode.NONE -> Unit
                }
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Camera permission needed", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }, shape = RoundedCornerShape(50)) {
                    Text("Allow Camera", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Top controls
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { showGrid = !showGrid }) {
                    Icon(Icons.Rounded.GridOn, contentDescription = "Grid", tint = if (showGrid) Color.White else Color.White.copy(0.45f))
                }
                IconButton(onClick = { torchOn = !torchOn }) {
                    Icon(if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff, contentDescription = "Torch", tint = Color.White)
                }
                IconButton(onClick = { useFront = !useFront }) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                }
            }
        }

        // Bottom guide selector + shutter button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.58f))
                .padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (guide == CameraGuideMode.DOCUMENT) {
                    AuraModePill(
                        label = if (autoCapture) "Auto ON" else "Auto",
                        selected = autoCapture,
                        onClick = { autoCapture = !autoCapture },
                    )
                }
                CameraGuideMode.entries.forEach { mode ->
                    AuraModePill(
                        label = mode.label,
                        selected = guide == mode,
                        onClick = { guide = mode },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, Color.White.copy(0.35f)),
                ) {
                    Text(
                        text = "${capturedUris.size} shot${if (capturedUris.size == 1) "" else "s"}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                // Crisp hardware shutter button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(3.dp, Color.White, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(if (capturing) Color.Gray else Color.White)
                        .clickable(enabled = hasPermission && !capturing) { fireShutter() },
                )
                Button(
                    onClick = { onCaptured(capturedUris.toList()) },
                    enabled = capturedUris.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Use", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
