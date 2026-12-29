package com.likhith.auradocs.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Crisp custom Canvas mini-wireframe graphics giving AuraDocs' Toolkit a flagship,
 * designer-crafted identity instead of generic circle-icon rows.
 */
@Composable
fun WordStudioMiniGraphic(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    MiniGraphicSurface(modifier) {
        Canvas(modifier = Modifier.width(56.dp).height(40.dp)) {
            val w = size.width; val h = size.height
            // Mini document page
            drawRoundRect(
                color = scheme.onSurface.copy(alpha = 0.14f),
                topLeft = Offset(w * 0.18f, h * 0.04f),
                size = Size(w * 0.64f, h * 0.92f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.4.dp.toPx()),
            )
            // Header rule
            drawLine(scheme.onSurface, Offset(w * 0.28f, h * 0.24f), Offset(w * 0.56f, h * 0.24f), 2.4.dp.toPx(), StrokeCap.Round)
            // Body lines
            drawLine(scheme.onSurfaceVariant, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.72f, h * 0.42f), 1.6.dp.toPx(), StrokeCap.Round)
            drawLine(scheme.onSurfaceVariant, Offset(w * 0.28f, h * 0.56f), Offset(w * 0.66f, h * 0.56f), 1.6.dp.toPx(), StrokeCap.Round)
            // Mini table box
            drawRect(scheme.onSurfaceVariant.copy(alpha = 0.7f), Offset(w * 0.28f, h * 0.68f), Size(w * 0.44f, h * 0.20f), style = Stroke(1.dp.toPx()))
            drawLine(scheme.onSurfaceVariant.copy(alpha = 0.7f), Offset(w * 0.50f, h * 0.68f), Offset(w * 0.50f, h * 0.88f), 1.dp.toPx())
        }
    }
}

@Composable
fun ConvertHubMiniGraphic(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    MiniGraphicSurface(modifier) {
        Canvas(modifier = Modifier.width(62.dp).height(40.dp)) {
            val w = size.width; val h = size.height
            // Left PDF block
            drawRoundRect(scheme.onSurface.copy(alpha = 0.20f), Offset(w * 0.06f, h * 0.16f), Size(w * 0.30f, h * 0.68f), CornerRadius(5f, 5f))
            drawLine(scheme.onSurface, Offset(w * 0.12f, h * 0.42f), Offset(w * 0.30f, h * 0.42f), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(scheme.onSurfaceVariant, Offset(w * 0.12f, h * 0.58f), Offset(w * 0.26f, h * 0.58f), 1.5.dp.toPx(), StrokeCap.Round)
            // Bidirectional arrows
            drawLine(OFFLINE_DOT_GREEN, Offset(w * 0.41f, h * 0.42f), Offset(w * 0.59f, h * 0.42f), 2.dp.toPx(), StrokeCap.Round)
            drawLine(scheme.onSurface, Offset(w * 0.41f, h * 0.58f), Offset(w * 0.59f, h * 0.58f), 2.dp.toPx(), StrokeCap.Round)
            // Right DOCX block
            drawRoundRect(scheme.onSurface.copy(alpha = 0.90f), Offset(w * 0.64f, h * 0.16f), Size(w * 0.30f, h * 0.68f), CornerRadius(5f, 5f))
            drawLine(scheme.background, Offset(w * 0.70f, h * 0.42f), Offset(w * 0.88f, h * 0.42f), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(scheme.background.copy(alpha = 0.7f), Offset(w * 0.70f, h * 0.58f), Offset(w * 0.84f, h * 0.58f), 1.5.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
fun CompressionLabMiniGraphic(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    MiniGraphicSurface(modifier) {
        Canvas(modifier = Modifier.width(62.dp).height(40.dp)) {
            val w = size.width; val h = size.height
            // Before bar (full width)
            drawRoundRect(scheme.onSurfaceVariant.copy(alpha = 0.38f), Offset(w * 0.08f, h * 0.22f), Size(w * 0.84f, h * 0.18f), CornerRadius(10f, 10f))
            // After bar (compact emerald!)
            drawRoundRect(OFFLINE_DOT_GREEN, Offset(w * 0.08f, h * 0.58f), Size(w * 0.28f, h * 0.18f), CornerRadius(10f, 10f))
            drawLine(scheme.onSurfaceVariant, Offset(w * 0.44f, h * 0.67f), Offset(w * 0.76f, h * 0.67f), 1.6.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
fun CameraGuideMiniGraphic(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    MiniGraphicSurface(modifier) {
        Canvas(modifier = Modifier.width(56.dp).height(40.dp)) {
            val w = size.width; val h = size.height
            val dash = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
            drawRoundRect(scheme.onSurface, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f), CornerRadius(6f, 6f), style = Stroke(1.5.dp.toPx()))
            // Oval head silhouette
            drawOval(scheme.onSurfaceVariant, Offset(w * 0.34f, h * 0.24f), Size(w * 0.32f, h * 0.50f), style = dash)
            drawCircle(OFFLINE_DOT_GREEN, radius = 3.dp.toPx(), center = Offset(w * 0.80f, h * 0.22f))
        }
    }
}

@Composable
fun PassportGridMiniGraphic(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    MiniGraphicSurface(modifier) {
        Canvas(modifier = Modifier.width(56.dp).height(40.dp)) {
            val w = size.width; val h = size.height
            val cw = w * 0.17f; val ch = h * 0.34f
            val gap = w * 0.04f
            val sx = (w - (4 * cw + 3 * gap)) / 2f
            val sy = (h - (2 * ch + gap)) / 2f
            for (r in 0..1) {
                for (c in 0..3) {
                    drawRoundRect(
                        color = if (r == 0 && c == 0) scheme.onSurface else scheme.onSurface.copy(alpha = 0.28f),
                        topLeft = Offset(sx + c * (cw + gap), sy + r * (ch + gap)),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniGraphicSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.surfaceContainerHigh)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
