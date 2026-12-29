package com.likhith.auradocs.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhith.auradocs.pipeline.OutputImageFormat
import com.likhith.auradocs.pipeline.PdfUtilitiesEngine
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.FileGlyphKind
import com.likhith.auradocs.ui.components.MiniFileGlyph
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

enum class PdfPickerPurpose(val title: String) {
    TO_IMAGES("Select Pages → Images"),
    EXTRACT_PDF("Select Pages → New PDF"),
    TO_WORD("Select Pages → Word"),
    SIGN_PAGE("Pick Page to Sign"),
}

/**
 * **Visual PDF Page Picker** — tap 1, 2, any custom pages, or All!
 * Lazy-renders thumbnails with built-in Android `PdfRenderer` and supports
 * **long-press zoom preview**, **All / Clear / Odd / Even / Invert** chips,
 * and reuse across **PDF→Images**, **Extract PDF**, **PDF→Word**, and **Direct PDF Signer**.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PdfPagePickerScreen(
    pdfUri: Uri,
    purpose: PdfPickerPurpose,
    onClose: () -> Unit,
    onConfirmToImages: (selected1Based: List<Int>, format: OutputImageFormat, dpiScale: Float, stitchLong: Boolean, zipAll: Boolean) -> Unit,
    onConfirmExtractPdf: (selected1Based: List<Int>) -> Unit,
    onConfirmToWord: (selected1Based: List<Int>, useOcr: Boolean) -> Unit,
    onConfirmSignPage: (pageIndex0Based: Int) -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    var tempFile by remember(pdfUri) { mutableStateOf<File?>(null) }
    var pfd by remember(pdfUri) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember(pdfUri) { mutableStateOf<PdfRenderer?>(null) }
    val renderMutex = remember(pdfUri) { Mutex() }

    var pageCount by remember(pdfUri) { mutableIntStateOf(0) }
    var loading by remember(pdfUri) { mutableStateOf(true) }
    var loadError by remember(pdfUri) { mutableStateOf<String?>(null) }
    val thumbs = remember(pdfUri) { mutableStateMapOf<Int, Bitmap>() }
    var selectedPages by remember(pdfUri) { mutableStateOf<List<Int>>(emptyList()) } // 1-based ordered
    var zoomPageIndex by remember { mutableStateOf<Int?>(null) }
    var zoomBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Options for TO_IMAGES / TO_WORD
    var imgFormat by remember { mutableStateOf(OutputImageFormat.JPEG) }
    var dpiScale by remember { mutableFloatStateOf(2.0f) }
    var outputMode by remember { mutableIntStateOf(0) } // 0 = Separate, 1 = ZIP, 2 = Stitch Long
    var useOcr by remember { mutableStateOf(true) }

    LaunchedEffect(pdfUri) {
        loading = true
        loadError = null
        runCatching {
            withContext(Dispatchers.IO) {
                val f = File(context.cacheDir, "picker_${System.currentTimeMillis()}.pdf")
                context.contentResolver.openInputStream(pdfUri)?.use { inp ->
                    FileOutputStream(f).use { inp.copyTo(it) }
                } ?: error("Could not open PDF")
                val desc = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(desc)
                tempFile = f
                pfd = desc
                renderer = r
                pageCount = r.pageCount
                // Pre-select page 1 for instant feedback
                selectedPages = if (r.pageCount > 0) listOf(1) else emptyList()
            }
        }.onFailure { err ->
            loadError = err.message ?: "Failed to read PDF"
        }
        loading = false
    }

    DisposableEffect(pdfUri) {
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            runCatching { tempFile?.delete() }
        }
    }

    LaunchedEffect(zoomPageIndex, renderer) {
        val idx = zoomPageIndex
        val r = renderer
        if (idx != null && r != null) {
            zoomBitmap = withContext(Dispatchers.IO) {
                renderMutex.withLock {
                    runCatching { renderPdfPage(r, idx, 1080) }.getOrNull()
                }
            }
        } else {
            zoomBitmap = null
        }
    }

    if (zoomPageIndex != null) {
        AlertDialog(
            onDismissRequest = { zoomPageIndex = null },
            title = { Text("Page ${zoomPageIndex!! + 1} Preview") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val zb = zoomBitmap
                    if (zb != null) {
                        Image(
                            bitmap = zb.asImageBitmap(),
                            contentDescription = "Zoom preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                        )
                    } else {
                        CircularProgressIndicator(color = OFFLINE_DOT_GREEN)
                    }
                }
            },
            confirmButton = {
                val p1 = zoomPageIndex!! + 1
                TextButton(onClick = {
                    if (purpose == PdfPickerPurpose.SIGN_PAGE) {
                        val p0 = zoomPageIndex!!
                        zoomPageIndex = null
                        onConfirmSignPage(p0)
                    } else {
                        selectedPages = if (p1 in selectedPages) selectedPages - p1 else selectedPages + p1
                        zoomPageIndex = null
                    }
                }) {
                    Text(
                        if (purpose == PdfPickerPurpose.SIGN_PAGE) "Sign This Page"
                        else if (p1 in selectedPages) "Deselect" else "Select Page",
                    )
                }
            },
            dismissButton = { TextButton(onClick = { zoomPageIndex = null }) { Text("Close") } },
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(scheme.background)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(purpose.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onBackground)
                Text(
                    if (pageCount > 0) {
                        if (purpose == PdfPickerPurpose.SIGN_PAGE) "$pageCount page(s) · Tap page to sign"
                        else "${selectedPages.size} of $pageCount selected · Hold page to zoom"
                    } else {
                        "Reading PDF pages..."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selectedPages.isNotEmpty() && purpose != PdfPickerPurpose.SIGN_PAGE) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant,
                )
            }
        }

        // Quick selection chips (All / Clear / Odd / Even / Invert)
        if (pageCount > 0 && purpose != PdfPickerPurpose.SIGN_PAGE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = PAGE_GUTTER, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AuraModePill("All ($pageCount)", selected = selectedPages.size == pageCount, onClick = {
                    selectedPages = (1..pageCount).toList()
                })
                AuraModePill("Clear", selected = selectedPages.isEmpty(), onClick = {
                    selectedPages = emptyList()
                })
                AuraModePill("Odd", selected = false, onClick = {
                    selectedPages = PdfUtilitiesEngine.selectOddPages(pageCount)
                })
                AuraModePill("Even", selected = false, onClick = {
                    selectedPages = PdfUtilitiesEngine.selectEvenPages(pageCount)
                })
                AuraModePill("Invert", selected = false, onClick = {
                    selectedPages = PdfUtilitiesEngine.invertSelection(selectedPages.toSet(), pageCount)
                })
            }
        }

        // Main Thumbnail Grid
        when {
            loading -> Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(color = OFFLINE_DOT_GREEN)
                    Text("Loading PDF pages...", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            loadError != null -> Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Could not open PDF: $loadError", color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            else -> {
                val pageList = remember(pageCount) { (0 until pageCount).toList() }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(pageList, key = { it }) { idx ->
                        val p1 = idx + 1
                        val selOrder = selectedPages.indexOf(p1)
                        val isSelected = selOrder >= 0

                        LaunchedEffect(idx, renderer) {
                            if (thumbs[idx] == null && renderer != null) {
                                val bmp = withContext(Dispatchers.IO) {
                                    renderMutex.withLock {
                                        runCatching { renderPdfPage(renderer!!, idx, 360) }.getOrNull()
                                    }
                                }
                                if (bmp != null) thumbs[idx] = bmp
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.surfaceContainerLow,
                            border = BorderStroke(
                                if (isSelected && purpose != PdfPickerPurpose.SIGN_PAGE) 2.dp else 0.75.dp,
                                if (isSelected && purpose != PdfPickerPurpose.SIGN_PAGE) OFFLINE_DOT_GREEN else scheme.outline.copy(alpha = 0.28f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (purpose == PdfPickerPurpose.SIGN_PAGE) {
                                            onConfirmSignPage(idx)
                                        } else {
                                            selectedPages = if (isSelected) selectedPages - p1 else selectedPages + p1
                                        }
                                    },
                                    onLongClick = { zoomPageIndex = idx },
                                ),
                        ) {
                            Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.74f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val t = thumbs[idx]
                                    if (t != null) {
                                        Image(
                                            bitmap = t.asImageBitmap(),
                                            contentDescription = "Page $p1",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = OFFLINE_DOT_GREEN)
                                    }

                                    // Selection order / checkmark badge
                                    if (purpose != PdfPickerPurpose.SIGN_PAGE) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) OFFLINE_DOT_GREEN else Color.Black.copy(alpha = 0.48f))
                                                .border(1.2.dp, Color.White, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isSelected) {
                                                Text(
                                                    "${selOrder + 1}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF052E16),
                                                )
                                            }
                                        }
                                    }

                                    // Zoom icon cue
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(5.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.55f))
                                            .clickable { zoomPageIndex = idx },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom", tint = Color.White, modifier = Modifier.size(13.dp))
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Page $p1",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = scheme.onSurface,
                                    )
                                    if (isSelected && purpose != PdfPickerPurpose.SIGN_PAGE) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = OFFLINE_DOT_GREEN, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls & Action Bar
        if (purpose != PdfPickerPurpose.SIGN_PAGE && pageCount > 0) {
            Surface(
                color = scheme.surface,
                border = BorderStroke(0.6.dp, scheme.outline.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (purpose == PdfPickerPurpose.TO_IMAGES) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutputImageFormat.entries.forEach { fmt ->
                                AuraModePill(fmt.label, selected = imgFormat == fmt, onClick = { imgFormat = fmt }, modifier = Modifier.weight(1f))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(1.5f to "150 DPI", 2.0f to "200 DPI", 2.8f to "300 DPI").forEach { (sc, lbl) ->
                                AuraModePill(lbl, selected = dpiScale == sc, onClick = { dpiScale = sc }, modifier = Modifier.weight(1f))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            AuraModePill("Separate", selected = outputMode == 0, onClick = { outputMode = 0 }, modifier = Modifier.weight(1f))
                            AuraModePill("Single ZIP", selected = outputMode == 1, onClick = { outputMode = 1 }, modifier = Modifier.weight(1f))
                            AuraModePill("Stitch Long", selected = outputMode == 2, onClick = { outputMode = 2 }, modifier = Modifier.weight(1f))
                        }
                    } else if (purpose == PdfPickerPurpose.TO_WORD) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Use offline OCR if scanned pages", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            Switch(checked = useOcr, onCheckedChange = { useOcr = it })
                        }
                    }

                    Button(
                        onClick = {
                            if (selectedPages.isEmpty()) return@Button
                            when (purpose) {
                                PdfPickerPurpose.TO_IMAGES -> onConfirmToImages(
                                    selectedPages,
                                    imgFormat,
                                    dpiScale,
                                    outputMode == 2,
                                    outputMode == 1,
                                )
                                PdfPickerPurpose.EXTRACT_PDF -> onConfirmExtractPdf(selectedPages)
                                PdfPickerPurpose.TO_WORD -> onConfirmToWord(selectedPages, useOcr)
                                PdfPickerPurpose.SIGN_PAGE -> Unit
                            }
                        },
                        enabled = selectedPages.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        MiniFileGlyph(
                            kind = when (purpose) {
                                PdfPickerPurpose.TO_IMAGES -> if (outputMode == 1) FileGlyphKind.ZIP else FileGlyphKind.IMAGE
                                PdfPickerPurpose.TO_WORD -> FileGlyphKind.DOCX
                                else -> FileGlyphKind.PDF
                            },
                            size = 18.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        val label = when (purpose) {
                            PdfPickerPurpose.TO_IMAGES -> "Export ${selectedPages.size} Page(s) → ${if (outputMode == 1) "ZIP" else if (outputMode == 2) "Long ${imgFormat.label}" else imgFormat.label}"
                            PdfPickerPurpose.EXTRACT_PDF -> "Extract ${selectedPages.size} Page(s) → PDF"
                            PdfPickerPurpose.TO_WORD -> "Convert ${selectedPages.size} Page(s) → Word"
                            PdfPickerPurpose.SIGN_PAGE -> "Continue"
                        }
                        Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun renderPdfPage(renderer: PdfRenderer, pageIndex: Int, maxSide: Int): Bitmap {
    val page = renderer.openPage(pageIndex)
    val scale = min(maxSide.toFloat() / page.width.coerceAtLeast(1), maxSide.toFloat() / page.height.coerceAtLeast(1))
    val w = (page.width * scale).roundToInt().coerceAtLeast(1)
    val h = (page.height * scale).roundToInt().coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    Canvas(bmp).drawColor(AndroidColor.WHITE)
    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    page.close()
    return bmp
}
