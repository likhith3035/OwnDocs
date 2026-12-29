package com.likhith.auradocs.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.likhith.auradocs.data.VaultRepository
import com.likhith.auradocs.pipeline.CompressionSummary
import com.likhith.auradocs.pipeline.CustomSizeMath
import com.likhith.auradocs.pipeline.OutputImageFormat
import com.likhith.auradocs.pipeline.PdfCompressionLevel
import com.likhith.auradocs.pipeline.SizeUnit
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.FileGlyphKind
import com.likhith.auradocs.ui.components.MiniFileGlyph
import com.likhith.auradocs.R
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import com.likhith.auradocs.ui.components.appText

/**
 * Full offline **Compression Lab** supporting:
 * - PDF compression (`Extreme / Balanced / Print HQ / Exact KB` + Grayscale)
 * - Single & Batch Image compression (`JPG / WebP / PNG` + quality + resolution + Exact KB + ZIP)
 * - Live Before → After size savings meter
 */
@Composable
fun CompressionLabScreen(
    lastSummary: CompressionSummary?,
    onBack: () -> Unit,
    onCompressPdf: (Uri, PdfCompressionLevel, Int?, Boolean) -> Unit,
    onCompressImages: (List<Uri>, OutputImageFormat, Int, Int?, Int?, Boolean, Boolean, Int?, Int?) -> Unit,
    onShareSummary: (CompressionSummary) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var tab by remember { mutableStateOf(0) } // 0 = PDF, 1 = Images
    var pdfLevel by remember { mutableStateOf(PdfCompressionLevel.BALANCED) }
    var targetKbText by remember { mutableStateOf("200") }
    var grayscale by remember { mutableStateOf(false) }

    var imgFormat by remember { mutableStateOf(OutputImageFormat.JPEG) }
    var imgQuality by remember { mutableFloatStateOf(78f) }
    var imgMaxDim by remember { mutableStateOf<Int?>(1920) }
    var useExactKbForImg by remember { mutableStateOf(false) }
    var batchZip by remember { mutableStateOf(false) }
    var useCustomSize by remember { mutableStateOf(false) }
    var sizeUnit by remember { mutableStateOf(SizeUnit.PX) }
    var customWText by remember { mutableStateOf("240") }
    var customHText by remember { mutableStateOf("320") }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val kb = targetKbText.toIntOrNull()?.coerceIn(40, 20000)
            onCompressPdf(uri, pdfLevel, kb, grayscale)
        }
    }
    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(25)) { uris ->
        if (uris.isNotEmpty()) {
            val kb = if (useExactKbForImg) targetKbText.toIntOrNull()?.coerceIn(10, 10000) else null
            val resolved = if (useCustomSize) {
                val w = customWText.toFloatOrNull() ?: 240f
                val h = customHText.toFloatOrNull() ?: 320f
                CustomSizeMath.resolvePx(w, h, sizeUnit, dpi = 300)
            } else {
                null
            }
            onCompressImages(
                uris,
                imgFormat,
                imgQuality.toInt(),
                imgMaxDim,
                kb,
                grayscale,
                batchZip || uris.size > 1,
                resolved?.first,
                resolved?.second,
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(scheme.background),
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onBackground)
                }
                Column {
                    Text(appText(R.string.comp_title), style = MaterialTheme.typography.headlineSmall, color = scheme.onBackground)
                    Text(appText(R.string.comp_sub), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AuraModePill("PDF Compress", selected = tab == 0, onClick = { tab = 0 }, modifier = Modifier.weight(1f))
                AuraModePill("Images / Batch", selected = tab == 1, onClick = { tab = 1 }, modifier = Modifier.weight(1f))
            }
        }

        if (tab == 0) {
            item {
                AuraHairlineCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Compression Level", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PdfCompressionLevel.entries.forEach { lvl ->
                                AuraModePill(lvl.label, selected = pdfLevel == lvl, onClick = { pdfLevel = lvl })
                            }
                        }
                        Text(pdfLevel.subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)

                        if (pdfLevel == PdfCompressionLevel.EXACT_KB) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(100, 200, 300, 500, 1000, 2000).forEach { kb ->
                                    AuraModePill(
                                        label = if (kb >= 1000) "${kb / 1000}MB" else "${kb}KB",
                                        selected = targetKbText == kb.toString(),
                                        onClick = { targetKbText = kb.toString() },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = targetKbText,
                                onValueChange = { targetKbText = it.filter(Char::isDigit).take(5) },
                                label = { Text("Target max KB") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Grayscale Boost", style = MaterialTheme.typography.bodyMedium)
                                Text("Shrinks text PDFs 40–60% extra", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                            Switch(checked = grayscale, onCheckedChange = { grayscale = it })
                        }

                        Button(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick PDF & Compress", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            item {
                AuraHairlineCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Output Format", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutputImageFormat.entries.forEach { fmt ->
                                AuraModePill(fmt.label, selected = imgFormat == fmt, onClick = { imgFormat = fmt })
                            }
                        }

                        Text("Max Resolution", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(null to "Original", 1920 to "1920px", 1280 to "1280px", 800 to "800px").forEach { (dim, lbl) ->
                                AuraModePill(lbl, selected = imgMaxDim == dim, onClick = { imgMaxDim = dim })
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Custom Width × Height (px / cm)", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = useCustomSize, onCheckedChange = { useCustomSize = it })
                        }

                        if (useCustomSize) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SizeUnit.entries.forEach { u ->
                                    AuraModePill(
                                        label = if (u == SizeUnit.CM) "cm (300 DPI)" else "px",
                                        selected = sizeUnit == u,
                                        onClick = {
                                            sizeUnit = u
                                            if (u == SizeUnit.CM) { customWText = "3.5"; customHText = "4.5" }
                                            else { customWText = "240"; customHText = "320" }
                                        },
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = customWText,
                                    onValueChange = { s -> customWText = s.filter { it.isDigit() || it == '.' }.take(6) },
                                    label = { Text("Width (${sizeUnit.label})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = customHText,
                                    onValueChange = { s -> customHText = s.filter { it.isDigit() || it == '.' }.take(6) },
                                    label = { Text("Height (${sizeUnit.label})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            val pw = customWText.toFloatOrNull() ?: 0f
                            val ph = customHText.toFloatOrNull() ?: 0f
                            if (pw > 0f && ph > 0f) {
                                val (rx, ry) = CustomSizeMath.resolvePx(pw, ph, sizeUnit, dpi = 300)
                                Text(
                                    "Output size: $rx × $ry px",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.primary,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Exact Target KB Mode", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = useExactKbForImg, onCheckedChange = { useExactKbForImg = it })
                        }

                        if (useExactKbForImg) {
                            OutlinedTextField(
                                value = targetKbText,
                                onValueChange = { targetKbText = it.filter(Char::isDigit).take(4) },
                                label = { Text("Target max KB (e.g. 50, 100, 200)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Quality ${imgQuality.toInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(82.dp))
                                Slider(value = imgQuality, onValueChange = { imgQuality = it }, valueRange = 15f..100f, modifier = Modifier.weight(1f))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Grayscale", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = grayscale, onCheckedChange = { grayscale = it })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Bundle as ZIP archive", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = batchZip, onCheckedChange = { batchZip = it })
                        }

                        Button(
                            onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Images & Compress", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        lastSummary?.let { s ->
            item {
                AuraHairlineCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Last Result · Saved ${s.savedPercent}%", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Text(
                            "${VaultRepository.formatBytes(s.originalBytes)}  →  ${VaultRepository.formatBytes(s.compressedBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        LinearProgressIndicator(
                            progress = { (s.compressedBytes.toFloat() / s.originalBytes.coerceAtLeast(1L)).coerceIn(0.05f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        )
                        Text("${s.outFile.name} · ${s.details}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        Button(onClick = { onShareSummary(s) }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share / Send Result", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Unified offline **Convert Hub**:
 * - PDF → Word (.docx) [Digital + Scanned OCR], JPG/PNG/WebP, Long Stitched Image, TXT/MD/HTML
 * - Word (.docx) → PDF, TXT, MD, HTML, or Open in Word Studio
 * - Images → Word (.docx) or convert format (`JPG ↔ PNG ↔ WebP`)
 * - TXT / MD / CSV → Word (.docx) or PDF
 */
@Composable
fun ConvertHubScreen(
    onBack: () -> Unit,
    onPdfToWord: (Uri, Boolean) -> Unit,
    onPdfToImages: (Uri, OutputImageFormat, Float, String, Boolean) -> Unit,
    onPdfToTextFormat: (Uri, String) -> Unit,
    onDocxImportToStudio: (Uri) -> Unit,
    onDocxToPdf: (Uri) -> Unit,
    onImagesToWord: (List<Uri>) -> Unit,
    onTextFileToWord: (Uri, String) -> Unit,
    onOpenPdfPicker: ((Uri, PdfPickerPurpose) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    var pdfImgFormat by remember { mutableStateOf(OutputImageFormat.JPEG) }
    var dpiScale by remember { mutableFloatStateOf(2.0f) }
    var rangeSpec by remember { mutableStateOf("") }
    var stitchLong by remember { mutableStateOf(false) }
    var ocrFallback by remember { mutableStateOf(true) }

    val pdfToWordPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (onOpenPdfPicker != null) onOpenPdfPicker(uri, PdfPickerPurpose.TO_WORD)
            else onPdfToWord(uri, ocrFallback)
        }
    }
    val pdfToImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (onOpenPdfPicker != null) onOpenPdfPicker(uri, PdfPickerPurpose.TO_IMAGES)
            else onPdfToImages(uri, pdfImgFormat, dpiScale, rangeSpec, stitchLong)
        }
    }
    var pendingTextExt by remember { mutableStateOf("txt") }
    val pdfToTextPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPdfToTextFormat(uri, pendingTextExt)
    }
    val docxOpenPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onDocxImportToStudio(uri)
    }
    val docxToPdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onDocxToPdf(uri)
    }
    val imgsToDocxPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) onImagesToWord(uris)
    }
    var pendingImportKind by remember { mutableStateOf("txt") }
    val textImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onTextFileToWord(uri, pendingImportKind)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(scheme.background),
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onBackground)
                }
                Column {
                    Text(appText(R.string.conv_title), style = MaterialTheme.typography.headlineSmall, color = scheme.onBackground)
                    Text(appText(R.string.conv_sub), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("PDF → DOCX", "DOCX → PDF", "PDF → JPG/WebP", "IMG → DOCX", "MD/CSV → Table").forEach { tag ->
                    AuraModePill(label = tag, selected = false, onClick = {})
                }
            }
        }

        // PDF → Word (.docx)
        item {
            AuraHairlineCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniFileGlyph(kind = FileGlyphKind.PDF, size = 26.dp)
                        Text("→", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                        MiniFileGlyph(kind = FileGlyphKind.DOCX, size = 26.dp)
                        Text("PDF → Editable Word (.docx)", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Use offline OCR if scanned PDF", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        Switch(checked = ocrFallback, onCheckedChange = { ocrFallback = it })
                    }
                    Button(
                        onClick = { pdfToWordPicker.launch(arrayOf("application/pdf")) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    ) { Text("Pick PDF → Open in Word Studio", fontWeight = FontWeight.Bold) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("txt" to "→ TXT", "md" to "→ MD", "html" to "→ HTML").forEach { (ext, lbl) ->
                            OutlinedButton(
                                onClick = { pendingTextExt = ext; pdfToTextPicker.launch(arrayOf("application/pdf")) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f),
                            ) { Text(lbl, maxLines = 1) }
                        }
                    }
                }
            }
        }

        // Word (.docx) → PDF / Edit
        item {
            AuraHairlineCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniFileGlyph(kind = FileGlyphKind.DOCX, size = 26.dp)
                        Text("→", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                        MiniFileGlyph(kind = FileGlyphKind.PDF, size = 26.dp)
                        Text("Word (.docx) → PDF / Edit", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { docxToPdfPicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "*/*")) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) { Text("Word → PDF", fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = { docxOpenPicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "*/*")) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) { Text("Edit .docx") }
                    }
                }
            }
        }

        // PDF → Images (JPG/PNG/WebP + DPI + Range + Long Stitched Image)
        item {
            AuraHairlineCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PDF → Images (Pro Options)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutputImageFormat.entries.forEach { f ->
                            AuraModePill(f.label, selected = pdfImgFormat == f, onClick = { pdfImgFormat = f })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1.5f to "150 DPI", 2.0f to "200 DPI", 2.8f to "300 DPI").forEach { (sc, lbl) ->
                            AuraModePill(lbl, selected = dpiScale == sc, onClick = { dpiScale = sc })
                        }
                    }
                    OutlinedTextField(
                        value = rangeSpec,
                        onValueChange = { rangeSpec = it },
                        label = { Text("Pages (blank = all, e.g. 1-3, 5)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Stitch into one long image", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = stitchLong, onCheckedChange = { stitchLong = it })
                    }
                    Button(
                        onClick = { pdfToImgPicker.launch(arrayOf("application/pdf")) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    ) { Text("Pick PDF & Render Images", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // Images / TXT / MD / CSV → Word (.docx)
        item {
            AuraHairlineCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Images / Notes / CSV → Word (.docx)", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = { imgsToDocxPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Images → Word Report", fontWeight = FontWeight.Bold) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("txt" to "TXT → Doc", "md" to "MD → Doc", "csv" to "CSV → Table").forEach { (kind, lbl) ->
                            OutlinedButton(
                                onClick = { pendingImportKind = kind; textImportPicker.launch(arrayOf("text/*", "*/*")) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f),
                            ) { Text(lbl, maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}
