package com.likhith.auradocs.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.likhith.auradocs.data.CropQuad
import com.likhith.auradocs.data.NormPoint
import com.likhith.auradocs.data.ScanPage
import com.likhith.auradocs.engine.FallbackQuadDetector
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Non-destructive manual re-crop studio with a **live 3x circular zoom loupe** above the
 * active corner handle — lets users adjust certificate borders to pixel precision in 1 second.
 */
@Composable
fun CropLoupeScreen(
    page: ScanPage,
    onCancel: () -> Unit,
    onApply: (CropQuad) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val bitmap: Bitmap? = remember(page.originalPath) {
        BitmapFactory.decodeFile(page.originalPath)
    }
    var quad by remember(page.id) { mutableStateOf(page.quad) }
    var activeHandle by remember { mutableIntStateOf(-1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Adjust Corners",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    text = "Drag any dot — 3× loupe shows exact edge",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
            }
            OutlinedButton(
                onClick = { quad = CropQuad.FULL_SAFE },
                shape = RoundedCornerShape(50),
            ) {
                Icon(Icons.Rounded.CropFree, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text("Full", color = Color.White)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                val imgBitmap = remember(bitmap) { bitmap.asImageBitmap() }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(bitmap) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val scale = min(w / bitmap.width, h / bitmap.height)
                                    val dw = bitmap.width * scale
                                    val dh = bitmap.height * scale
                                    val left = (w - dw) / 2f
                                    val top = (h - dh) / 2f
                                    val pts = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
                                    var bestIdx = -1
                                    var bestDist = 80f
                                    pts.forEachIndexed { idx, p ->
                                        val px = left + p.x * dw
                                        val py = top + p.y * dh
                                        val d = hypot(start.x - px, start.y - py)
                                        if (d < bestDist) {
                                            bestDist = d
                                            bestIdx = idx
                                        }
                                    }
                                    activeHandle = bestIdx
                                    if (bestIdx in 0..3) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = { activeHandle = -1 },
                                onDragCancel = { activeHandle = -1 },
                                onDrag = { change, _ ->
                                    if (activeHandle !in 0..3) return@detectDragGestures
                                    change.consume()
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val scale = min(w / bitmap.width, h / bitmap.height)
                                    val dw = bitmap.width * scale
                                    val dh = bitmap.height * scale
                                    val left = (w - dw) / 2f
                                    val top = (h - dh) / 2f
                                    val nx = ((change.position.x - left) / dw).coerceIn(0f, 1f)
                                    val ny = ((change.position.y - top) / dh).coerceIn(0f, 1f)
                                    val np = NormPoint(nx, ny)
                                    quad = when (activeHandle) {
                                        0 -> quad.copy(topLeft = np)
                                        1 -> quad.copy(topRight = np)
                                        2 -> quad.copy(bottomRight = np)
                                        else -> quad.copy(bottomLeft = np)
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
                        image = imgBitmap,
                        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                        dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
                    )

                    fun toPx(p: NormPoint) = Offset(left + p.x * dw, top + p.y * dh)
                    val tl = toPx(quad.topLeft)
                    val tr = toPx(quad.topRight)
                    val br = toPx(quad.bottomRight)
                    val bl = toPx(quad.bottomLeft)

                    val poly = Path().apply {
                        moveTo(tl.x, tl.y)
                        lineTo(tr.x, tr.y)
                        lineTo(br.x, br.y)
                        lineTo(bl.x, bl.y)
                        close()
                    }
                    drawPath(poly, color = Color(0x28FFFFFF))
                    drawPath(poly, color = Color.White, style = Stroke(width = 2.5.dp.toPx()))

                    val corners = listOf(tl, tr, br, bl)
                    corners.forEachIndexed { idx, c ->
                        val isAct = idx == activeHandle
                        drawCircle(Color.Black.copy(alpha = 0.55f), radius = (if (isAct) 15.dp else 12.dp).toPx(), center = c)
                        drawCircle(Color.White, radius = (if (isAct) 11.dp else 8.5.dp).toPx(), center = c)
                        if (isAct) {
                            drawCircle(Color.Black, radius = 3.5.dp.toPx(), center = c)
                        }
                    }

                    // Live 3x Zoom Magnifier Loupe right above the active handle!
                    if (activeHandle in 0..3) {
                        val target = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)[activeHandle]
                        val handlePos = corners[activeHandle]
                        val loupeR = 54.dp.toPx()
                        val loupeCx = handlePos.x.coerceIn(loupeR + 8f, size.width - loupeR - 8f)
                        val loupeCy = (handlePos.y - loupeR - 46.dp.toPx()).coerceAtLeast(loupeR + 8f)

                        val zoom = 3.0f
                        val drawW = dw * zoom
                        val drawH = dh * zoom
                        val imgLeft = loupeCx - target.x * drawW
                        val imgTop = loupeCy - target.y * drawH

                        val clipCircle = Path().apply {
                            addOval(
                                androidx.compose.ui.geometry.Rect(
                                    loupeCx - loupeR,
                                    loupeCy - loupeR,
                                    loupeCx + loupeR,
                                    loupeCy + loupeR,
                                ),
                            )
                        }
                        drawCircle(Color.Black, radius = loupeR + 3.dp.toPx(), center = Offset(loupeCx, loupeCy))
                        clipPath(clipCircle) {
                            drawImage(
                                image = imgBitmap,
                                dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                                dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                            )
                            // Crisp crosshair inside loupe
                            drawLine(Color.White.copy(alpha = 0.85f), Offset(loupeCx - 16f, loupeCy), Offset(loupeCx + 16f, loupeCy), strokeWidth = 1.8f)
                            drawLine(Color.White.copy(alpha = 0.85f), Offset(loupeCx, loupeCy - 16f), Offset(loupeCx, loupeCy + 16f), strokeWidth = 1.8f)
                        }
                        drawCircle(Color.White, radius = loupeR, center = Offset(loupeCx, loupeCy), style = Stroke(width = 2.5.dp.toPx()))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    val safe = FallbackQuadDetector.expandWithSafeMargin(quad, 0.02f)
                    quad = safe
                },
                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                shape = RoundedCornerShape(50),
            ) {
                Text("+2% Safe Margin", color = Color.White, maxLines = 1)
            }
            Button(
                onClick = {
                    val ordered = FallbackQuadDetector.orderQuad(
                        listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft),
                    )
                    onApply(ordered)
                },
                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                shape = RoundedCornerShape(50),
            ) {
                Icon(Icons.Rounded.Done, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Apply Crop", fontWeight = FontWeight.Bold)
            }
        }
    }
}
