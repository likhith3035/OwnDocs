package com.likhith.auradocs.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * **Direct Vector-Preserving PDF Signer** — pick any page of an existing PDF,
 * drag your saved transparent signature PNG to the exact line, optionally stamp today's date,
 * and export the signed PDF without converting any page to blurry images!
 */
@Composable
fun DirectPdfSignerScreen(
    pdfUri: Uri,
    pageIndex0Based: Int,
    savedSignatures: List<File>,
    onClose: () -> Unit,
    onCreateSignature: () -> Unit,
    onApplySign: (signatureFile: File, cxFrac: Float, cyFrac: Float, widthFrac: Float, dateText: String?) -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    var pageBitmap by remember(pdfUri, pageIndex0Based) { mutableStateOf<Bitmap?>(null) }
    var selectedSig by remember(savedSignatures) { mutableStateOf(savedSignatures.firstOrNull()) }
    var sigBmp by remember(selectedSig) { mutableStateOf<Bitmap?>(null) }
    var cxFrac by remember { mutableFloatStateOf(0.72f) }
    var cyFrac by remember { mutableFloatStateOf(0.84f) }
    var widthFrac by remember { mutableFloatStateOf(0.24f) }
    var includeDate by remember { mutableStateOf(true) }
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    val dateLabel = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()) }

    LaunchedEffect(pdfUri, pageIndex0Based) {
        pageBitmap = withContext(Dispatchers.IO) {
            val tmp = File(context.cacheDir, "sign_prev_${System.currentTimeMillis()}.pdf")
            try {
                context.contentResolver.openInputStream(pdfUri)?.use { inp ->
                    FileOutputStream(tmp).use { inp.copyTo(it) }
                } ?: return@withContext null
                ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { r ->
                        val safe = pageIndex0Based.coerceIn(0, (r.pageCount - 1).coerceAtLeast(0))
                        val p = r.openPage(safe)
                        val sc = min(1080f / p.width.coerceAtLeast(1), 1480f / p.height.coerceAtLeast(1))
                        val bmp = Bitmap.createBitmap(
                            (p.width * sc).roundToInt().coerceAtLeast(1),
                            (p.height * sc).roundToInt().coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888,
                        )
                        Canvas(bmp).drawColor(AndroidColor.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        p.close()
                        bmp
                    }
                }
            } finally {
                tmp.delete()
            }
        }
    }

    LaunchedEffect(selectedSig) {
        sigBmp = selectedSig?.let { f ->
            withContext(Dispatchers.IO) { BitmapFactory.decodeFile(f.absolutePath) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(scheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Sign PDF Page ${pageIndex0Based + 1}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onBackground)
                Text("Drag signature to exact spot · Vector-safe PDF", style = MaterialTheme.typography.labelSmall, color = OFFLINE_DOT_GREEN)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val pb = pageBitmap
            if (pb == null) {
                CircularProgressIndicator(color = OFFLINE_DOT_GREEN)
            } else {
                val aspect = pb.width.toFloat() / pb.height.coerceAtLeast(1)
                Box(
                    modifier = Modifier
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .border(0.8.dp, scheme.outline.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .onSizeChanged { boxSize = it },
                ) {
                    Image(
                        bitmap = pb.asImageBitmap(),
                        contentDescription = "PDF page",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    val sb = sigBmp
                    if (sb != null && boxSize.width > 10) {
                        val sigW = boxSize.width * widthFrac
                        val sigH = sigW * (sb.height.toFloat() / sb.width.coerceAtLeast(1))
                        val left = (cxFrac * boxSize.width - sigW / 2f).roundToInt()
                        val top = (cyFrac * boxSize.height - sigH / 2f).roundToInt()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset { IntOffset(left, top) }
                                .border(1.dp, OFFLINE_DOT_GREEN.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                .pointerInput(Unit) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        cxFrac = (cxFrac + drag.x / boxSize.width.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                                        cyFrac = (cyFrac + drag.y / boxSize.height.coerceAtLeast(1)).coerceIn(0.08f, 0.94f)
                                    }
                                }
                                .padding(2.dp),
                        ) {
                            Image(
                                bitmap = sb.asImageBitmap(),
                                contentDescription = "Signature",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .width((sigW / context.resources.displayMetrics.density).dp)
                                    .height((sigH / context.resources.displayMetrics.density).dp),
                            )
                            if (includeDate) {
                                Text(dateLabel, fontSize = 8.sp, color = Color(0xFF1E293B), fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        AuraHairlineCard(modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (savedSignatures.isEmpty()) {
                    Text(
                        "No saved signature yet — draw or extract one first in Tools → Signature.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = onCreateSignature, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Signature")
                    }
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        savedSignatures.forEachIndexed { i, f ->
                            val bmp = remember(f) { BitmapFactory.decodeFile(f.absolutePath) }
                            val active = selectedSig?.absolutePath == f.absolutePath
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(if (active) 2.dp else 0.8.dp, if (active) OFFLINE_DOT_GREEN else scheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .size(width = 78.dp, height = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedSig = f },
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Sig ${i + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(4.dp),
                                    )
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Size", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(42.dp))
                        Slider(value = widthFrac, onValueChange = { widthFrac = it }, valueRange = 0.12f..0.48f, modifier = Modifier.weight(1f))
                        Text("Date", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Switch(checked = includeDate, onCheckedChange = { includeDate = it })
                    }
                    Button(
                        onClick = {
                            selectedSig?.let { sig ->
                                onApplySign(sig, cxFrac, cyFrac, widthFrac, if (includeDate) dateLabel else null)
                            }
                        },
                        enabled = selectedSig != null,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Sign & Export PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
