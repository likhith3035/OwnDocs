package com.likhith.auradocs.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text

enum class FileGlyphKind { PDF, DOCX, IMAGE, ZIP, TEXT }

/**
 * Crisp Canvas-drawn **folded dog-ear file badge** (`PDF`, `DOCX`, `IMG`, `ZIP`, `TXT`)
 * replacing flat square-corner placeholders across Home, Vault, Tools, and Convert Hub.
 */
@Composable
fun FileTypeBadge(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    width: Dp = 40.dp,
    height: Dp = 46.dp,
) {
    val kind = when {
        label.equals("PDF", true) -> FileGlyphKind.PDF
        label.equals("DOCX", true) || label.equals("DOC", true) || label.equals("WORD", true) -> FileGlyphKind.DOCX
        label.equals("IMG", true) || label.equals("JPG", true) || label.equals("PNG", true) -> FileGlyphKind.IMAGE
        label.equals("ZIP", true) -> FileGlyphKind.ZIP
        else -> FileGlyphKind.TEXT
    }
    Box(modifier = modifier.size(width = width, height = height)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = w * 0.14f
            val fold = w * 0.28f

            // Main folded paper silhouette
            val paperPath = Path().apply {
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
                path = paperPath,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFEEF2F6)),
                ),
            )
            drawPath(
                path = paperPath,
                color = Color(0xFF0F172A).copy(alpha = 0.12f),
                style = Stroke(width = 1.dp.toPx()),
            )

            // Soft drop shadow beneath the folded ear
            val earShadow = Path().apply {
                moveTo(w - fold, fold)
                lineTo(w, fold)
                lineTo(w, fold + fold * 0.28f)
                close()
            }
            drawPath(earShadow, color = Color(0xFF0F172A).copy(alpha = 0.10f))

            // Folded dog-ear flap
            val flap = Path().apply {
                moveTo(w - fold, 0f)
                lineTo(w, fold)
                lineTo(w - fold + r * 0.35f, fold)
                quadraticTo(w - fold, fold, w - fold, fold - r * 0.35f)
                close()
            }
            drawPath(
                path = flap,
                brush = Brush.linearGradient(
                    listOf(accentColor.copy(alpha = 0.32f), accentColor.copy(alpha = 0.56f)),
                    start = Offset(w - fold, 0f),
                    end = Offset(w, fold),
                ),
            )

            // Upper emblem per file type
            drawFileEmblem(kind, accentColor, w, h, fold)

            // Bottom rounded label ribbon
            val stripH = h * 0.29f
            val stripPadX = w * 0.08f
            val stripPadB = h * 0.08f
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(stripPadX, h - stripH - stripPadB),
                size = Size(w - stripPadX * 2f, stripH),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            )
        }

        // Crisp label inside bottom ribbon
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = height * 0.08f + 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.take(4).uppercase(),
                fontSize = (width.value * 0.20f).sp,
                lineHeight = (width.value * 0.20f).sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp,
                color = Color.White,
                maxLines = 1,
            )
        }

        if (locked) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF0F172A),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(14.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = Color.White,
                        modifier = Modifier.size(9.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFileEmblem(
    kind: FileGlyphKind,
    accent: Color,
    w: Float,
    h: Float,
    fold: Float,
) {
    when (kind) {
        FileGlyphKind.PDF -> {
            // Clean crimson curve + crisp document lines reminiscent of classic PDF mark
            val loop = Path().apply {
                moveTo(w * 0.24f, h * 0.44f)
                cubicTo(w * 0.34f, h * 0.20f, w * 0.56f, h * 0.20f, w * 0.44f, h * 0.38f)
                cubicTo(w * 0.35f, h * 0.52f, w * 0.72f, h * 0.32f, w * 0.74f, h * 0.46f)
            }
            drawPath(
                path = loop,
                color = accent,
                style = Stroke(width = w * 0.068f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawLine(
                color = accent.copy(alpha = 0.28f),
                start = Offset(w * 0.20f, h * 0.54f),
                end = Offset(w * 0.74f, h * 0.54f),
                strokeWidth = w * 0.04f,
                cap = StrokeCap.Round,
            )
        }
        FileGlyphKind.DOCX -> {
            // Crisp geometric "W" mark + subtle royal blue lines
            val wPath = Path().apply {
                moveTo(w * 0.18f, h * 0.24f)
                lineTo(w * 0.24f, h * 0.46f)
                lineTo(w * 0.32f, h * 0.30f)
                lineTo(w * 0.40f, h * 0.46f)
                lineTo(w * 0.46f, h * 0.24f)
            }
            drawPath(
                path = wPath,
                color = accent,
                style = Stroke(width = w * 0.062f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val lineColor = accent.copy(alpha = 0.36f)
            drawLine(lineColor, Offset(w * 0.54f, h * 0.30f), Offset(w * 0.78f, h * 0.30f), w * 0.045f, StrokeCap.Round)
            drawLine(lineColor, Offset(w * 0.54f, h * 0.42f), Offset(w * 0.80f, h * 0.42f), w * 0.045f, StrokeCap.Round)
            drawLine(lineColor, Offset(w * 0.18f, h * 0.55f), Offset(w * 0.80f, h * 0.55f), w * 0.04f, StrokeCap.Round)
        }
        FileGlyphKind.IMAGE -> {
            // Mini rounded emerald mountain + sun scene
            drawRoundRect(
                color = accent.copy(alpha = 0.16f),
                topLeft = Offset(w * 0.18f, h * 0.20f),
                size = Size(w * 0.64f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            )
            drawCircle(accent, radius = w * 0.06f, center = Offset(w * 0.34f, h * 0.32f))
            val mtn = Path().apply {
                moveTo(w * 0.22f, h * 0.53f)
                lineTo(w * 0.46f, h * 0.35f)
                lineTo(w * 0.60f, h * 0.46f)
                lineTo(w * 0.70f, h * 0.38f)
                lineTo(w * 0.79f, h * 0.53f)
                close()
            }
            drawPath(mtn, color = accent)
        }
        FileGlyphKind.ZIP -> {
            // Crisp amber zipper teeth
            val cx = w * 0.34f
            for (i in 0..4) {
                val y = h * (0.14f + i * 0.085f)
                val x = if (i % 2 == 0) cx - w * 0.06f else cx + w * 0.01f
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(x, y),
                    size = Size(w * 0.10f, h * 0.048f),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
            drawLine(accent.copy(alpha = 0.35f), Offset(w * 0.54f, h * 0.36f), Offset(w * 0.78f, h * 0.36f), w * 0.045f, StrokeCap.Round)
            drawLine(accent.copy(alpha = 0.35f), Offset(w * 0.54f, h * 0.48f), Offset(w * 0.72f, h * 0.48f), w * 0.045f, StrokeCap.Round)
        }
        FileGlyphKind.TEXT -> {
            val lineColor = accent.copy(alpha = 0.55f)
            drawLine(accent, Offset(w * 0.20f, h * 0.24f), Offset(w - fold - w * 0.06f, h * 0.24f), w * 0.055f, StrokeCap.Round)
            drawLine(lineColor, Offset(w * 0.20f, h * 0.37f), Offset(w * 0.78f, h * 0.37f), w * 0.045f, StrokeCap.Round)
            drawLine(lineColor, Offset(w * 0.20f, h * 0.49f), Offset(w * 0.64f, h * 0.49f), w * 0.045f, StrokeCap.Round)
        }
    }
}

/** Crisp compact inline `PDF` / `DOCX` / `IMG` / `ZIP` icon tile for Tools & Quick Action rows. */
@Composable
fun MiniFileGlyph(
    kind: FileGlyphKind,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
) {
    val (label, color) = when (kind) {
        FileGlyphKind.PDF -> "PDF" to Color(0xFFE11D48)
        FileGlyphKind.DOCX -> "DOC" to Color(0xFF2563EB)
        FileGlyphKind.IMAGE -> "IMG" to Color(0xFF16A34A)
        FileGlyphKind.ZIP -> "ZIP" to Color(0xFFD97706)
        FileGlyphKind.TEXT -> "TXT" to Color(0xFF475569)
    }
    FileTypeBadge(
        label = label,
        accentColor = color,
        width = size * 0.86f,
        height = size,
        modifier = modifier,
    )
}

val PDF_CRIMSON = Color(0xFFE11D48)
val DOCX_BLUE = Color(0xFF2563EB)
val IMG_EMERALD = Color(0xFF16A34A)
val ZIP_AMBER = Color(0xFFD97706)
