package com.likhith.auradocs.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.likhith.auradocs.data.RedactBox
import com.likhith.auradocs.data.ScanPage
import com.likhith.auradocs.data.WatermarkConfig
import com.likhith.auradocs.pipeline.ImageFilters
import com.likhith.auradocs.pipeline.SmartNamer
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive **Permanent Redact (Masked Aadhaar / Blackout)** editor.
 * Drag across any sensitive region (Aadhaar first 8 digits, account #, phone) to burn solid black pixels on export.
 */
@Composable
fun RedactScreen(
    page: ScanPage,
    onCancel: () -> Unit,
    onApply: (List<RedactBox>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bitmap: Bitmap? = remember(page.processedPath) { BitmapFactory.decodeFile(page.processedPath) }
    val boxes = remember(page.id) { mutableStateListOf<RedactBox>().apply { addAll(page.redactions) } }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(scheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Redact Sensitive Info", style = MaterialTheme.typography.titleMedium, color = scheme.onBackground)
                Text(
                    "Drag rectangles to permanently blackout on export",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (boxes.isNotEmpty()) {
                IconButton(onClick = { boxes.clear() }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear all", tint = scheme.onSurfaceVariant)
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.surfaceContainerLow)
                .border(0.8.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                val imgBmp = remember(bitmap) { bitmap.asImageBitmap() }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(bitmap) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    dragStart = start
                                    dragEnd = start
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    dragEnd = change.position
                                },
                                onDragCancel = {
                                    dragStart = null
                                    dragEnd = null
                                },
                                onDragEnd = {
                                    val s = dragStart
                                    val e = dragEnd
                                    dragStart = null
                                    dragEnd = null
                                    if (s != null && e != null) {
                                        val w = size.width.toFloat()
                                        val h = size.height.toFloat()
                                        val scale = min(w / bitmap.width, h / bitmap.height)
                                        val dw = bitmap.width * scale
                                        val dh = bitmap.height * scale
                                        val left = (w - dw) / 2f
                                        val top = (h - dh) / 2f
                                        val b = RedactBox(
                                            id = UUID.randomUUID().toString(),
                                            leftFrac = (s.x - left) / dw,
                                            topFrac = (s.y - top) / dh,
                                            rightFrac = (e.x - left) / dw,
                                            bottomFrac = (e.y - top) / dh,
                                        ).normalized()
                                        if (b.rightFrac - b.leftFrac > 0.02f && b.bottomFrac - b.topFrac > 0.015f) {
                                            boxes.add(b)
                                        }
                                    }
                                },
                            )
                        },
                ) {
                    val scale = min(size.width / bitmap.width, size.height / bitmap.height)
                    val dw = bitmap.width * scale
                    val dh = bitmap.height * scale
                    val left = (size.width - dw) / 2f
                    val top = (size.height - dh) / 2f

                    drawImage(
                        image = imgBmp,
                        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                        dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
                    )
                    boxes.forEach { b ->
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(left + b.leftFrac * dw, top + b.topFrac * dh),
                            size = Size((b.rightFrac - b.leftFrac) * dw, (b.bottomFrac - b.topFrac) * dh),
                        )
                    }
                    val s = dragStart
                    val e = dragEnd
                    if (s != null && e != null) {
                        val rx = minOf(s.x, e.x)
                        val ry = minOf(s.y, e.y)
                        val rw = kotlin.math.abs(e.x - s.x)
                        val rh = kotlin.math.abs(e.y - s.y)
                        drawRect(Color.Black.copy(alpha = 0.72f), Offset(rx, ry), Size(rw, rh))
                        drawRect(Color.White, Offset(rx, ry), Size(rw, rh), style = Stroke(width = 2.dp.toPx()))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { if (boxes.isNotEmpty()) boxes.removeAt(boxes.lastIndex) },
                enabled = boxes.isNotEmpty(),
                modifier = Modifier.weight(0.75f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(50),
            ) { Text("Undo") }
            Button(
                onClick = { onApply(boxes.toList()) },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(50),
            ) {
                Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Redaction (${boxes.size})", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Interactive **Anti-Misuse Diagonal Watermark** studio.
 * Protects shared Aadhaar/PAN/license scans ("ONLY FOR SIM VERIFICATION · 29 DEC 2026").
 */
@Composable
fun WatermarkScreen(
    page: ScanPage,
    onCancel: () -> Unit,
    onApply: (WatermarkConfig?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val baseBitmap: Bitmap? = remember(page.originalPath, page.processedPath) {
        BitmapFactory.decodeFile(page.processedPath) ?: BitmapFactory.decodeFile(page.originalPath)
    }
    var wmText by remember { mutableStateOf(page.watermark?.text ?: SmartNamer.WATERMARK_PRESETS.first()) }
    var opacity by remember { mutableFloatStateOf(page.watermark?.opacity ?: 0.24f) }
    var includeDate by remember { mutableStateOf(page.watermark?.includeDate ?: true) }

    val previewBitmap = remember(baseBitmap, wmText, opacity, includeDate) {
        baseBitmap?.let {
            if (wmText.isBlank()) it
            else ImageFilters.applyWatermark(it, WatermarkConfig(wmText, opacity, includeDate))
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(scheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Anti-Misuse Watermark", style = MaterialTheme.typography.titleMedium, color = scheme.onBackground)
                Text("Stamp purpose & date before sharing IDs", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            if (page.watermark != null) {
                IconButton(onClick = { onApply(null) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove watermark", tint = scheme.onSurfaceVariant)
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.surfaceContainerLow)
                .border(0.8.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Watermark preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SmartNamer.WATERMARK_PRESETS.forEach { preset ->
                    com.likhith.auradocs.ui.components.AuraModePill(
                        label = preset.removePrefix("ONLY FOR "),
                        selected = wmText.equals(preset, ignoreCase = true),
                        onClick = { wmText = preset },
                    )
                }
            }
            OutlinedTextField(
                value = wmText,
                onValueChange = { wmText = it.take(48) },
                label = { Text("Watermark text") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Strength", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(62.dp))
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.10f..0.48f, modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Include today's date", style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
                Switch(checked = includeDate, onCheckedChange = { includeDate = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onApply(null) },
                    modifier = Modifier.weight(0.75f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(50),
                ) { Text("Remove") }
                Button(
                    onClick = {
                        onApply(
                            if (wmText.isBlank()) null
                            else WatermarkConfig(wmText.trim(), opacity, includeDate),
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
