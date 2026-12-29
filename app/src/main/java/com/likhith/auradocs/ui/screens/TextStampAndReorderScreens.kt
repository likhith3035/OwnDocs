package com.likhith.auradocs.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.data.ScanPage
import com.likhith.auradocs.data.TextStamp
import com.likhith.auradocs.pipeline.ImageFilters
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.AuraModePill
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Interactive **Form-Fill Text Stamp** overlay: type Name, Roll No., Self-Attested, Date, or Place,
 * drag directly onto the document, tune size/weight/color, and save non-destructively.
 */
@Composable
fun TextStampScreen(
    page: ScanPage,
    onCancel: () -> Unit,
    onApply: (List<TextStamp>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val baseBitmap: Bitmap? = remember(page.originalPath, page.processedPath) {
        BitmapFactory.decodeFile(page.processedPath) ?: BitmapFactory.decodeFile(page.originalPath)
    }
    val stamps = remember(page.id) { mutableStateListOf<TextStamp>().apply { addAll(page.textStamps) } }
    var textInput by remember { mutableStateOf("Self-Attested") }
    var sizeFrac by remember { mutableFloatStateOf(0.036f) }
    var isBold by remember { mutableStateOf(true) }
    var selectedColor by remember { mutableLongStateOf(0xFF0A2472L) }
    var selectedIdx by remember { mutableIntStateOf(stamps.lastIndex) }

    val colorOptions = listOf(
        "Navy" to 0xFF0A2472L,
        "Black" to 0xFF111111L,
        "Red" to 0xFFB91C1CL,
        "Slate" to 0xFF334155L,
    )
    val todayLabel = remember { SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()) }
    val presets = listOf("Self-Attested", todayLabel, "Verified True Copy", "Place: ")

    val previewBitmap = remember(baseBitmap, stamps.toList()) {
        baseBitmap?.let {
            if (stamps.isEmpty()) it else ImageFilters.compositeTextStamps(it, stamps.toList())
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
                Text("Form-Fill Text Stamp", style = MaterialTheme.typography.titleMedium, color = scheme.onBackground)
                Text("Add text & drag anywhere on page", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            if (stamps.isNotEmpty()) {
                IconButton(onClick = { stamps.clear(); selectedIdx = -1 }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear all", tint = scheme.onSurfaceVariant)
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
                .border(0.8.dp, scheme.outline.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                .pointerInput(stamps.size, selectedIdx) {
                    detectDragGestures { change, drag ->
                        if (selectedIdx !in stamps.indices) return@detectDragGestures
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val cur = stamps[selectedIdx]
                        stamps[selectedIdx] = cur.copy(
                            centerXFrac = cur.centerXFrac + drag.x / w,
                            centerYFrac = cur.centerYFrac + drag.y / h,
                        ).clamped()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Text stamp preview",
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                presets.forEach { preset ->
                    AuraModePill(
                        label = preset.trim(),
                        selected = textInput == preset,
                        onClick = { textInput = preset },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it.take(80) },
                    label = { Text("Text (Name / Roll No / Date)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            stamps.add(
                                TextStamp(
                                    id = UUID.randomUUID().toString(),
                                    text = textInput.trim(),
                                    centerXFrac = 0.50f,
                                    centerYFrac = (0.35f + stamps.size * 0.1f).coerceAtMost(0.88f),
                                    sizeFrac = sizeFrac,
                                    isBold = isBold,
                                    colorHex = selectedColor,
                                ),
                            )
                            selectedIdx = stamps.lastIndex
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Add")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Size", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.width(40.dp))
                Slider(
                    value = sizeFrac,
                    onValueChange = { v ->
                        sizeFrac = v
                        if (selectedIdx in stamps.indices) {
                            stamps[selectedIdx] = stamps[selectedIdx].copy(sizeFrac = v)
                        }
                    },
                    valueRange = 0.020f..0.075f,
                    modifier = Modifier.weight(1f),
                )
                Text("Bold", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = isBold,
                    onCheckedChange = { b ->
                        isBold = b
                        if (selectedIdx in stamps.indices) {
                            stamps[selectedIdx] = stamps[selectedIdx].copy(isBold = b)
                        }
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                colorOptions.forEach { (label, hex) ->
                    val active = selectedColor == hex
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) scheme.surfaceContainerHighest else scheme.surfaceContainer,
                        border = BorderStroke(if (active) 1.5.dp else 0.7.dp, if (active) scheme.onSurface else scheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                            selectedColor = hex
                            if (selectedIdx in stamps.indices) {
                                stamps[selectedIdx] = stamps[selectedIdx].copy(colorHex = hex)
                            }
                        },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(hex)))
                            Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurface)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        if (stamps.isNotEmpty()) {
                            stamps.removeAt(stamps.lastIndex)
                            selectedIdx = stamps.lastIndex
                        }
                    },
                    enabled = stamps.isNotEmpty(),
                    modifier = Modifier.weight(0.75f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(50),
                ) { Text("Undo") }
                Button(
                    onClick = { onApply(stamps.toList()) },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save (${stamps.size})", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Visual **Page Reorder / Duplicate / Copy-to-Doc Grid** for multi-page packets.
 */
@Composable
fun PageReorderScreen(
    doc: AuraDocument,
    otherDocs: List<AuraDocument>,
    onClose: () -> Unit,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit,
    onDuplicatePage: (pageIndex: Int) -> Unit,
    onCopyPageToDoc: (pageId: String, targetDocId: String) -> Unit,
    onDeletePage: (pageIndex: Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()
    var copySourcePage by remember { mutableStateOf<ScanPage?>(null) }
    var draggingPageId by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragTargetIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val currentPages by rememberUpdatedState(doc.pages)
    val currentOnMovePage by rememberUpdatedState(onMovePage)

    copySourcePage?.let { page ->
        AlertDialog(
            onDismissRequest = { copySourcePage = null },
            title = { Text("Copy Page to Document") },
            text = {
                if (otherDocs.isEmpty()) {
                    Text("No other documents in your vault yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        otherDocs.forEach { target ->
                            AuraHairlineCard(onClick = {
                                copySourcePage = null
                                onCopyPageToDoc(page.id, target.id)
                            }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = target.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${target.pages.size}p",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { copySourcePage = null }) { Text("Close") } },
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(scheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Done", tint = scheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Organize Pages", style = MaterialTheme.typography.titleMedium, color = scheme.onBackground)
                Text(
                    if (draggingPageId != null && dragTargetIndex >= 0) {
                        "Drop at position #${dragTargetIndex + 1}"
                    } else {
                        "${doc.pages.size} page(s) · Hold & drag to reorder"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (draggingPageId != null) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant,
                )
            }
            Button(onClick = onClose, shape = RoundedCornerShape(50)) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            itemsIndexed(doc.pages, key = { _, p -> p.id }) { idx, page ->
                val isDragging = draggingPageId == page.id
                val isDropTarget = draggingPageId != null && !isDragging && dragTargetIndex == idx
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.surfaceContainerLow,
                    border = BorderStroke(
                        if (isDragging || isDropTarget) 2.dp else 0.8.dp,
                        if (isDragging || isDropTarget) OFFLINE_DOT_GREEN else scheme.outline.copy(alpha = 0.28f),
                    ),
                    shadowElevation = if (isDragging) 12.dp else 0.dp,
                    modifier = Modifier
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            if (isDragging) {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                scaleX = 1.05f
                                scaleY = 1.05f
                            } else if (isDropTarget) {
                                scaleX = 0.96f
                                scaleY = 0.96f
                            }
                        }
                        .pointerInput(page.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    val start = currentPages.indexOfFirst { it.id == page.id }
                                    if (start >= 0 && currentPages.size > 1) {
                                        draggingPageId = page.id
                                        dragStartIndex = start
                                        dragTargetIndex = start
                                        dragOffset = Offset.Zero
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDrag = { change, amount ->
                                    if (draggingPageId == page.id) {
                                        change.consume()
                                        dragOffset += amount
                                        val draggedItem = gridState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == page.id }
                                        if (draggedItem != null) {
                                            val centerX = draggedItem.offset.x + draggedItem.size.width / 2f + dragOffset.x
                                            val centerY = draggedItem.offset.y + draggedItem.size.height / 2f + dragOffset.y
                                            val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                                centerX >= info.offset.x &&
                                                    centerX <= info.offset.x + info.size.width &&
                                                    centerY >= info.offset.y &&
                                                    centerY <= info.offset.y + info.size.height
                                            }
                                            if (hit != null && hit.index != dragTargetIndex) {
                                                dragTargetIndex = hit.index
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (draggingPageId == page.id) {
                                        val from = dragStartIndex
                                        val to = dragTargetIndex
                                        draggingPageId = null
                                        dragStartIndex = -1
                                        dragTargetIndex = -1
                                        dragOffset = Offset.Zero
                                        if (from >= 0 && to >= 0 && from != to) {
                                            currentOnMovePage(from, to)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    draggingPageId = null
                                    dragStartIndex = -1
                                    dragTargetIndex = -1
                                    dragOffset = Offset.Zero
                                },
                            )
                        },
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(scheme.surfaceContainerHigh),
                        ) {
                            AsyncImage(
                                model = File(page.processedPath),
                                contentDescription = page.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = scheme.background.copy(alpha = 0.85f),
                                modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onMovePage(idx, idx - 1) },
                                enabled = idx > 0,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move earlier", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onMovePage(idx, idx + 1) },
                                enabled = idx < doc.pages.lastIndex,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move later", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onDuplicatePage(idx) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { copySourcePage = page },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = "Copy to doc", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onDeletePage(idx) },
                                enabled = doc.pages.size > 1,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
