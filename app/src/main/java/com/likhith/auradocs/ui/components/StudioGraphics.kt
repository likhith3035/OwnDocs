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
    MiniGraphicSurface(modifier) {
        MiniFileGlyph(kind = FileGlyphKind.DOCX, size = 38.dp)
    }
}

@Composable
fun ConvertHubMiniGraphic(modifier: Modifier = Modifier) {
    MiniGraphicSurface(modifier) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
        ) {
            MiniFileGlyph(kind = FileGlyphKind.PDF, size = 30.dp)
            Canvas(modifier = Modifier.width(12.dp).height(16.dp)) {
                drawLine(OFFLINE_DOT_GREEN, Offset(0f, size.height * 0.34f), Offset(size.width, size.height * 0.34f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF94A3B8), Offset(0f, size.height * 0.68f), Offset(size.width, size.height * 0.68f), 2.dp.toPx(), StrokeCap.Round)
            }
            MiniFileGlyph(kind = FileGlyphKind.DOCX, size = 30.dp)
        }
    }
}

@Composable
fun CompressionLabMiniGraphic(modifier: Modifier = Modifier) {
    MiniGraphicSurface(modifier) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            MiniFileGlyph(kind = FileGlyphKind.ZIP, size = 32.dp)
            Canvas(modifier = Modifier.width(24.dp).height(24.dp)) {
                val w = size.width; val h = size.height
                drawRoundRect(Color(0xFF64748B).copy(alpha = 0.45f), Offset(0f, h * 0.22f), Size(w, h * 0.2f), CornerRadius(6f, 6f))
                drawRoundRect(OFFLINE_DOT_GREEN, Offset(0f, h * 0.58f), Size(w * 0.48f, h * 0.2f), CornerRadius(6f, 6f))
            }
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
