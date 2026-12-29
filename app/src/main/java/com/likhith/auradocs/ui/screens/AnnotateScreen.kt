package com.likhith.auradocs.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.Brush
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.likhith.auradocs.data.ScanPage
import kotlin.math.min
import kotlin.math.roundToInt

private enum class MarkupTool(val label: String) {
    HIGHLIGHTER("Highlight"),
    PEN("Pen"),
    WHITEOUT("Eraser"),
}

private data class MarkupStroke(
    val tool: MarkupTool,
    val color: Color,
    val widthFrac: Float,
    /** Normalized [0..1] points relative to the rendered bitmap rect. */
    val points: List<Offset>,
)

/**
 * Interactive **Highlighter, Pen Doodle & Whiteout Smudge/Binder-Hole Eraser** overlay.
 * Exports a crisp transparent PNG layer composited non-destructively onto the page!
 */
@Composable
fun AnnotateScreen(
    page: ScanPage,
    onCancel: () -> Unit,
    onClearOverlay: () -> Unit,
    onApply: (Bitmap) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bitmap = remember(page.processedPath) { BitmapFactory.decodeFile(page.processedPath) }
    val strokes = remember(page.id) { mutableStateListOf<MarkupStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var tool by remember { mutableStateOf(MarkupTool.HIGHLIGHTER) }
    var strokeScale by remember { mutableFloatStateOf(0.032f) }
    var colorIdx by remember { mutableIntStateOf(0) }

    val highlightColors = listOf(
        Color(0x66FACC15), // Yellow highlighter
        Color(0x6622C55E), // Emerald highlighter
        Color(0x6638BDF8), // Sky highlighter
        Color(0x66F472B6), // Pink highlighter
    )
    val penColors = listOf(
        Color(0xFF0A2472), // Navy ink
        Color(0xFF111111), // Black ink
        Color(0xFFDC2626), // Red ink
        Color(0xFF15803D), // Green ink
    )
    val currentColor = when (tool) {
        MarkupTool.HIGHLIGHTER -> highlightColors[colorIdx % highlightColors.size]
        MarkupTool.PEN -> penColors[colorIdx % penColors.size]
        MarkupTool.WHITEOUT -> Color.White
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
                Text("Annotate & Retouch", style = MaterialTheme.typography.titleMedium, color = scheme.onBackground)
                Text("Highlight notes, draw, or erase smudges & binder holes", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            if (page.markupOverlayPath != null || strokes.isNotEmpty()) {
                IconButton(onClick = { strokes.clear(); onClearOverlay() }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear markup", tint = scheme.onSurfaceVariant)
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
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
                        .pointerInput(bitmap, tool, currentColor, strokeScale) {
                            detectDragGestures(
                                onDragStart = { p ->
                                    val sc = min(size.width.toFloat() / bitmap.width, size.height.toFloat() / bitmap.height)
                                    val dw = bitmap.width * sc; val dh = bitmap.height * sc
                                    val left = (size.width - dw) / 2f; val top = (size.height - dh) / 2f
                                    activePoints = listOf(Offset(((p.x - left) / dw).coerceIn(0f, 1f), ((p.y - top) / dh).coerceIn(0f, 1f)))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val sc = min(size.width.toFloat() / bitmap.width, size.height.toFloat() / bitmap.height)
                                    val dw = bitmap.width * sc; val dh = bitmap.height * sc
                                    val left = (size.width - dw) / 2f; val top = (size.height - dh) / 2f
                                    val np = Offset(((change.position.x - left) / dw).coerceIn(0f, 1f), ((change.position.y - top) / dh).coerceIn(0f, 1f))
                                    activePoints = activePoints + np
                                },
                                onDragEnd = {
                                    if (activePoints.size > 1) {
                                        strokes.add(MarkupStroke(tool, currentColor, strokeScale, activePoints))
                                    }
                                    activePoints = emptyList()
                                },
                                onDragCancel = { activePoints = emptyList() },
                            )
                        },
                ) {
                    val sc = min(size.width / bitmap.width, size.height / bitmap.height)
                    val dw = bitmap.width * sc; val dh = bitmap.height * sc
                    val left = (size.width - dw) / 2f; val top = (size.height - dh) / 2f

                    drawImage(imgBmp, dstOffset = IntOffset(left.roundToInt(), top.roundToInt()), dstSize = IntSize(dw.roundToInt(), dh.roundToInt()))

                    val all = strokes + listOfNotNull(
                        activePoints.takeIf { it.size > 1 }?.let { MarkupStroke(tool, currentColor, strokeScale, it) },
                    )
                    all.forEach { st ->
                        val p = Path().apply {
                            moveTo(left + st.points.first().x * dw, top + st.points.first().y * dh)
                            st.points.drop(1).forEach { lineTo(left + it.x * dw, top + it.y * dh) }
                        }
                        val widthPx = when (st.tool) {
                            MarkupTool.HIGHLIGHTER -> st.widthFrac * dw * 1.4f
                            MarkupTool.WHITEOUT -> st.widthFrac * dw * 1.2f
                            MarkupTool.PEN -> st.widthFrac * dw * 0.35f
                        }.coerceAtLeast(3f)
                        drawPath(p, color = st.color, style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Tool tabs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple(MarkupTool.HIGHLIGHTER, Icons.Rounded.Brush, "Highlight"),
                    Triple(MarkupTool.PEN, Icons.Rounded.Draw, "Pen"),
                    Triple(MarkupTool.WHITEOUT, Icons.Rounded.AutoFixOff, "Eraser"),
                ).forEach { (t, icon, label) ->
                    val active = tool == t
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) scheme.onSurface else scheme.surfaceContainer,
                        border = BorderStroke(0.8.dp, if (active) scheme.onSurface else scheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).clickable { tool = t },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            Icon(icon, contentDescription = null, tint = if (active) scheme.surface else scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (active) scheme.surface else scheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (tool != MarkupTool.WHITEOUT) {
                val palette = if (tool == MarkupTool.HIGHLIGHTER) highlightColors else penColors
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Color", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    palette.forEachIndexed { idx, col ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(col.copy(alpha = 1f))
                                .border(if (idx == colorIdx % palette.size) 2.5.dp else 1.dp, if (idx == colorIdx % palette.size) scheme.onSurface else Color.Gray, CircleShape)
                                .clickable { colorIdx = idx },
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Size", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(38.dp))
                Slider(value = strokeScale, onValueChange = { strokeScale = it }, valueRange = 0.012f..0.065f, modifier = Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                    enabled = strokes.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(0.75f).heightIn(min = 44.dp),
                ) { Text("Undo") }
                Button(
                    onClick = {
                        val b = bitmap ?: return@Button
                        val overlay = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
                        val c = AndroidCanvas(overlay)
                        // Seed with existing overlay so edits stack cleanly
                        page.markupOverlayPath?.let { path ->
                            BitmapFactory.decodeFile(path)?.let { prev ->
                                c.drawBitmap(prev, null, android.graphics.Rect(0, 0, b.width, b.height), null)
                                prev.recycle()
                            }
                        }
                        strokes.forEach { st ->
                            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                                color = st.color.toArgb()
                                style = AndroidPaint.Style.STROKE
                                strokeCap = AndroidPaint.Cap.ROUND
                                strokeJoin = AndroidPaint.Join.ROUND
                                strokeWidth = when (st.tool) {
                                    MarkupTool.HIGHLIGHTER -> st.widthFrac * b.width * 1.4f
                                    MarkupTool.WHITEOUT -> st.widthFrac * b.width * 1.2f
                                    MarkupTool.PEN -> st.widthFrac * b.width * 0.35f
                                }.coerceAtLeast(4f)
                            }
                            val p = AndroidPath().apply {
                                moveTo(st.points.first().x * b.width, st.points.first().y * b.height)
                                st.points.drop(1).forEach { lineTo(it.x * b.width, it.y * b.height) }
                            }
                            c.drawPath(p, paint)
                        }
                        onApply(overlay)
                    },
                    enabled = strokes.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                ) {
                    Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Markup", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
