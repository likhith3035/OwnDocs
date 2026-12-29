package com.likhith.auradocs.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhith.auradocs.data.ScanPage
import com.likhith.auradocs.data.SignatureStamp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive non-destructive **Signature & Date Stamp** placer.
 * Users drag their saved transparent PNG signature directly onto any certificate or letter,
 * scale/rotate it smoothly, and optionally stamp today's date beneath it.
 */
@Composable
fun SignatureOverlayScreen(
    page: ScanPage,
    savedSignatures: List<File>,
    onCancel: () -> Unit,
    onCreateSignature: () -> Unit,
    onApplyStamps: (List<SignatureStamp>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val baseBitmap: Bitmap? = remember(page.originalPath, page.processedPath) {
        BitmapFactory.decodeFile(page.processedPath) ?: BitmapFactory.decodeFile(page.originalPath)
    }
    var selectedSigPath by remember(savedSignatures) {
        mutableStateOf(savedSignatures.firstOrNull()?.absolutePath)
    }
    val existing = page.stamps.lastOrNull()
    var centerX by remember { mutableFloatStateOf(existing?.centerXFrac ?: 0.72f) }
    var centerY by remember { mutableFloatStateOf(existing?.centerYFrac ?: 0.84f) }
    var widthFrac by remember { mutableFloatStateOf(existing?.widthFrac ?: 0.30f) }
    var rotationDeg by remember { mutableFloatStateOf(existing?.rotationDeg ?: 0f) }
    var includeDate by remember { mutableStateOf(!existing?.dateLabel.isNullOrBlank()) }
    val todayText = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()) }

    val sigBitmap = remember(selectedSigPath) {
        selectedSigPath?.let { p -> if (File(p).exists()) BitmapFactory.decodeFile(p) else null }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Place Signature", style = MaterialTheme.typography.titleMedium, color = scheme.onBackground)
                Text(
                    "Drag signature onto any spot on the page",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (page.stamps.isNotEmpty()) {
                IconButton(onClick = { onApplyStamps(emptyList()) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear stamps", tint = scheme.onSurfaceVariant)
                }
            }
        }

        // Page preview with live draggable signature overlay
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.surfaceContainerLow)
                .border(0.8.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current
            val boxW = with(density) { maxWidth.toPx() }
            val boxH = with(density) { maxHeight.toPx() }
            if (baseBitmap != null) {
                val scale = min(boxW / baseBitmap.width, boxH / baseBitmap.height)
                val drawW = baseBitmap.width * scale
                val drawH = baseBitmap.height * scale
                val left = (boxW - drawW) / 2f
                val top = (boxH - drawH) / 2f

                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = baseBitmap.asImageBitmap(),
                        contentDescription = page.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (sigBitmap != null) {
                        val sigWpx = drawW * widthFrac
                        val sigHpx = sigWpx * (sigBitmap.height.toFloat() / sigBitmap.width.coerceAtLeast(1).toFloat())
                        val sigWdp = with(density) { sigWpx.toDp() }
                        val sigHdp = with(density) { sigHpx.toDp() }
                        val offsetX = left + centerX * drawW - sigWpx / 2f
                        val offsetY = top + centerY * drawH - sigHpx / 2f

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                                .rotate(rotationDeg)
                                .pointerInput(drawW, drawH) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        centerX = (centerX + drag.x / drawW).coerceIn(0.08f, 0.92f)
                                        centerY = (centerY + drag.y / drawH).coerceIn(0.08f, 0.92f)
                                    }
                                }
                                .border(1.dp, Color(0xAA0A2472), RoundedCornerShape(6.dp))
                                .padding(4.dp),
                        ) {
                            Image(
                                bitmap = sigBitmap.asImageBitmap(),
                                contentDescription = "Signature",
                                modifier = Modifier.size(width = sigWdp, height = sigHdp),
                                contentScale = ContentScale.Fit,
                            )
                            if (includeDate) {
                                Text(
                                    text = todayText,
                                    color = Color(0xFF142042),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Signature picker + scale/rotation/date controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                savedSignatures.forEach { file ->
                    val bmp = remember(file.absolutePath) { BitmapFactory.decodeFile(file.absolutePath) }
                    val selected = file.absolutePath == selectedSigPath
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(if (selected) 2.dp else 0.8.dp, if (selected) scheme.onBackground else scheme.outline),
                        modifier = Modifier
                            .size(width = 76.dp, height = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedSigPath = file.absolutePath },
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Saved signature",
                                modifier = Modifier.fillMaxSize().padding(4.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onCreateSignature,
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Sign", maxLines = 1)
                }
            }

            if (sigBitmap != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Size", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(48.dp))
                    Slider(
                        value = widthFrac,
                        onValueChange = { widthFrac = it },
                        valueRange = 0.14f..0.70f,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tilt", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(48.dp))
                    Slider(
                        value = rotationDeg,
                        onValueChange = { rotationDeg = it },
                        valueRange = -25f..25f,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Stamp today's date ($todayText)", style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
                    Switch(checked = includeDate, onCheckedChange = { includeDate = it })
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(0.75f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(50),
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        val path = selectedSigPath ?: return@Button
                        val stamp = SignatureStamp(
                            id = UUID.randomUUID().toString(),
                            signaturePath = path,
                            centerXFrac = centerX,
                            centerYFrac = centerY,
                            widthFrac = widthFrac,
                            rotationDeg = rotationDeg,
                            dateLabel = if (includeDate) todayText else null,
                        ).clamped()
                        onApplyStamps(listOf(stamp))
                    },
                    enabled = selectedSigPath != null,
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stamp Page", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
