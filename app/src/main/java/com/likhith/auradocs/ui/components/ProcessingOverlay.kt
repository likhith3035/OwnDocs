package com.likhith.auradocs.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhith.auradocs.R

/**
 * Pure-Compose **120 Hz zero-bloat Processing Overlay** featuring OwnDocs' signature
 * emerald laser-scan animation gliding across a mini folded document + live message +
 * smooth progress bar + tap-blocking backdrop so users never think the app froze.
 */
@Composable
fun ProcessingOverlay(
    message: String?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val displayMsg = message?.takeIf { it.isNotBlank() } ?: appText(R.string.processing_default)
    val transition = rememberInfiniteTransition(label = "processing")
    val barProgress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweepBar",
    )
    val dotPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dots",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            // Swallow taps while working so nothing double-fires
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) {},
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = scheme.surfaceContainerLow,
            border = BorderStroke(0.9.dp, OFFLINE_DOT_GREEN.copy(alpha = 0.36f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .padding(horizontal = 12.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DocumentLaserScanGraphic(modifier = Modifier.size(width = 62.dp, height = 74.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = displayMsg.trimEnd('.'),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.width(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (i in 0..2) {
                            val active = dotPhase.toInt() == i
                            Box(
                                modifier = Modifier
                                    .size(if (active) 5.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) OFFLINE_DOT_GREEN
                                        else OFFLINE_DOT_GREEN.copy(alpha = 0.32f),
                                    ),
                            )
                        }
                    }
                }

                // Smooth emerald sweep progress track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(scheme.surfaceContainerHighest),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barW = size.width * 0.38f
                        val startX = barProgress * size.width
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    OFFLINE_DOT_GREEN,
                                    Color(0xFF86EFAC),
                                    OFFLINE_DOT_GREEN,
                                    Color.Transparent,
                                ),
                                startX = startX,
                                endX = startX + barW,
                            ),
                            topLeft = Offset(startX, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(size.height, size.height),
                        )
                    }
                }

                Text(
                    text = appText(R.string.processing_hint),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Crisp mini folded document with a smooth emerald laser bar scanning top-to-bottom. */
@Composable
fun DocumentLaserScanGraphic(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "laserScan")
    val scanFrac by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scanY",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.14f
        val fold = w * 0.28f

        val docPath = Path().apply {
            moveTo(r, 0f)
            lineTo(w - fold, 0f)
            lineTo(w, fold)
            lineTo(w, h - r)
            quadraticTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticTo(0f, h, 0f, h - r)
            lineTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            close()
        }

        drawPath(
            path = docPath,
            brush = Brush.verticalGradient(listOf(Color(0xFF1F2937), Color(0xFF111827))),
        )
        drawPath(
            path = docPath,
            color = Color.White.copy(alpha = 0.24f),
            style = Stroke(width = 1.4.dp.toPx()),
        )

        // Folded ear flap
        val flap = Path().apply {
            moveTo(w - fold, 0f)
            lineTo(w, fold)
            lineTo(w - fold, fold)
            close()
        }
        drawPath(flap, color = OFFLINE_DOT_GREEN.copy(alpha = 0.35f))

        // Mini document text lines
        val lineColor = Color.White.copy(alpha = 0.28f)
        drawLine(lineColor, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.60f, h * 0.26f), 2.2.dp.toPx(), StrokeCap.Round)
        drawLine(lineColor, Offset(w * 0.18f, h * 0.42f), Offset(w * 0.80f, h * 0.42f), 2.2.dp.toPx(), StrokeCap.Round)
        drawLine(lineColor, Offset(w * 0.18f, h * 0.58f), Offset(w * 0.74f, h * 0.58f), 2.2.dp.toPx(), StrokeCap.Round)
        drawLine(lineColor, Offset(w * 0.18f, h * 0.74f), Offset(w * 0.56f, h * 0.74f), 2.2.dp.toPx(), StrokeCap.Round)

        // Soft green laser trail glow
        val sy = h * scanFrac
        val glowH = h * 0.22f
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, OFFLINE_DOT_GREEN.copy(alpha = 0.32f), Color.Transparent),
                startY = sy - glowH / 2f,
                endY = sy + glowH / 2f,
            ),
            topLeft = Offset(2f, (sy - glowH / 2f).coerceAtLeast(2f)),
            size = Size(w - 4f, glowH),
        )
        // Bright emerald laser beam
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, OFFLINE_DOT_GREEN, Color(0xFFD1FAE5), OFFLINE_DOT_GREEN, Color.Transparent),
            ),
            start = Offset(-4f, sy),
            end = Offset(w + 4f, sy),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
