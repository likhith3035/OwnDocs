package com.likhith.auradocs.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhith.auradocs.R
import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.docx.WordDocument
import com.likhith.auradocs.pipeline.SmartSearchEngine
import com.likhith.auradocs.ui.AuraDocsUiState
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.FileGlyphKind
import com.likhith.auradocs.ui.components.FileTypeFoldBadge
import com.likhith.auradocs.ui.components.InlineSmartSearchBar
import com.likhith.auradocs.ui.components.MiniFileGlyph
import com.likhith.auradocs.ui.components.OFFLINE_DOT_GREEN
import com.likhith.auradocs.ui.components.PAGE_GUTTER
import com.likhith.auradocs.ui.components.VoiceSearchIconButton
import com.likhith.auradocs.ui.components.WHATSAPP_GREEN
import com.likhith.auradocs.ui.components.WhatsAppIcon
import com.likhith.auradocs.ui.components.appText
import com.likhith.auradocs.ui.components.formatRelativeTime

private sealed class RecentEntry {
    abstract val sortTimeMs: Long
    abstract val pinned: Boolean
    abstract val key: String

    data class Word(val doc: WordDocument) : RecentEntry() {
        override val sortTimeMs = doc.updatedAtMs
        override val pinned = doc.pinned
        override val key = "w-${doc.id}"
    }

    data class Scan(val doc: AuraDocument) : RecentEntry() {
        override val sortTimeMs = doc.updatedAtMs
        override val pinned = doc.pinned
        override val key = "s-${doc.id}"
    }
}

/**
 * Disciplined **AuraDocs Home Dashboard** matching AuraMusic's OLED monochrome + hairline craft
 * with subtle signature emerald accents, 4-column Bento stats, Quick Actions square grid,
 * and unified color-coded Recent Documents rows.
 */
@Composable
fun HomeDashboardScreen(
    state: AuraDocsUiState,
    onStartSmartScan: (DocMode) -> Unit,
    onOpenWhatsAppDirect: () -> Unit,
    onOpenNewWordDoc: () -> Unit,
    onOpenConvertHub: () -> Unit,
    onOpenCompressionLab: () -> Unit,
    onOpenIdCardStudio: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenScanDoc: (AuraDocument) -> Unit,
    onOpenWordDoc: (WordDocument) -> Unit,
    onTogglePinScan: (AuraDocument) -> Unit,
    onTogglePinWord: (WordDocument) -> Unit,
    onDeleteScan: (AuraDocument) -> Unit,
    onDeleteWord: (WordDocument) -> Unit,
    onSearchChange: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var showSearch by remember { mutableStateOf(false) }
    var showAlerts by remember { mutableStateOf(false) }
    var recentFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Word, 2=Scans

    val expiringDocs = remember(state.documents) {
        state.documents.filter { (it.daysUntilExpiry() ?: 999) <= 60 }
    }
    val totalPages = remember(state.documents) { state.documents.sumOf { it.pages.size } }

    val recentItems = remember(state.documents, state.wordDocuments, state.searchQuery, recentFilter) {
        val q = state.searchQuery.trim()
        if (q.isEmpty()) {
            val scans = if (recentFilter == 1) emptyList() else state.documents.map { RecentEntry.Scan(it) }
            val words = if (recentFilter == 2) emptyList() else state.wordDocuments.map { RecentEntry.Word(it) }
            (scans + words)
                .sortedWith(compareByDescending<RecentEntry> { it.pinned }.thenByDescending { it.sortTimeMs })
                .take(12)
        } else {
            val scanHits = if (recentFilter == 1) emptyList() else SmartSearchEngine.searchDocuments(state.documents, q)
                .map { it.score to RecentEntry.Scan(it.item) }
            val wordHits = if (recentFilter == 2) emptyList() else SmartSearchEngine.searchWordDocuments(state.wordDocuments, q)
                .map { it.score to RecentEntry.Word(it.item) }
            (scanHits + wordHits)
                .sortedByDescending { it.first }
                .map { it.second }
                .take(15)
        }
    }

    val matchingTools = remember(state.searchQuery) {
        val q = state.searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else listOf(
            Triple("WhatsApp Direct", "send chat number wa", onOpenWhatsAppDirect),
            Triple("Write Document (Word)", "word docx resume letter cv", onOpenNewWordDoc),
            Triple("Change File Type", "convert pdf word jpg png webp", onOpenConvertHub),
            Triple("Reduce File Size", "compress small shrink kb mb exact", onOpenCompressionLab),
            Triple("ID Card Front+Back", "aadhaar adhar pan voter license id", onOpenIdCardStudio),
            Triple("Passport Photos & Tools", "passport bg background selfie sign merge split nup white slides", onOpenTools),
        ).filter { (title, kw, _) -> SmartSearchEngine.matchesTool(q, title, kw) }
    }

    if (showAlerts) {
        AlertDialog(
            onDismissRequest = { showAlerts = false },
            title = { Text("Expiry Alerts", fontWeight = FontWeight.Bold) },
            text = {
                if (expiringDocs.isEmpty()) {
                    Text("No documents expiring within 60 days. Set reminders inside any scan's ⋮ menu.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        expiringDocs.forEach { d ->
                            val days = d.daysUntilExpiry() ?: 0
                            Text(
                                text = "• ${d.title}: ${if (days <= 0) "Expired" else "$days day(s) left"}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAlerts = false }) { Text("Done") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(scheme.background),
        contentPadding = PaddingValues(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Sleek header morphing seamlessly into single inline Search pill (zero duplicate search boxes!)
        item {
            AnimatedContent(
                targetState = showSearch,
                transitionSpec = { fadeIn(tween(140)).togetherWith(fadeOut(tween(100))) },
                label = "homeHeaderSearch",
            ) { searching ->
                if (searching) {
                    InlineSmartSearchBar(
                        query = state.searchQuery,
                        onQueryChange = onSearchChange,
                        placeholder = appText(R.string.search_placeholder),
                        languageTag = state.appLanguage,
                        onClose = { showSearch = false },
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_splash_logo),
                            contentDescription = "OwnDocs",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OwnDocs",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = scheme.onBackground,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(OFFLINE_DOT_GREEN))
                                Text(
                                    text = appText(R.string.local_first_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainer,
                            border = BorderStroke(0.7.dp, scheme.outline.copy(alpha = 0.35f)),
                        ) {
                            IconButton(onClick = { showSearch = true }, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = scheme.onSurface, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainer,
                            border = BorderStroke(0.7.dp, scheme.outline.copy(alpha = 0.35f)),
                        ) {
                            Box {
                                IconButton(onClick = { showAlerts = true }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Rounded.NotificationsNone, contentDescription = "Expiry alerts", tint = scheme.onSurface, modifier = Modifier.size(20.dp))
                                }
                                if (expiringDocs.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopEnd)
                                            .padding(1.dp)
                                            .clip(CircleShape)
                                            .background(OFFLINE_DOT_GREEN),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSearch) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.searchQuery.isBlank()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf("Passport", "Aadhaar", "Resume", "Small PDF", "Sign", "Merge").forEach { chip ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = scheme.surfaceContainer,
                                    border = BorderStroke(0.7.dp, scheme.outline.copy(alpha = 0.28f)),
                                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onSearchChange(chip) },
                                ) {
                                    Text(
                                        chip,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    } else if (matchingTools.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            matchingTools.forEach { (label, _, action) ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = OFFLINE_DOT_GREEN.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, OFFLINE_DOT_GREEN.copy(alpha = 0.55f)),
                                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = action),
                                ) {
                                    Text(
                                        "→ $label",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sleek Hero Banner with subtle emerald ambient sheen + real frosted-glass logo art
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(0.9.dp, scheme.outline.copy(alpha = 0.42f)),
                color = scheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable { onStartSmartScan(DocMode.CERTIFICATE) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    OFFLINE_DOT_GREEN.copy(alpha = 0.08f),
                                ),
                            ),
                        )
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = appText(R.string.hero_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 18.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = appText(R.string.hero_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, OFFLINE_DOT_GREEN.copy(alpha = 0.72f)),
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onStartSmartScan(DocMode.CERTIFICATE) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = appText(R.string.smart_scan),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = OFFLINE_DOT_GREEN,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Image(
                            painter = painterResource(id = R.drawable.ic_splash_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(92.dp).clip(RoundedCornerShape(18.dp)),
                        )
                    }
                }
            }
        }

        // 4-Column Equal-Width Bento Stat Tiles
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                BentoStatCard(Icons.Rounded.DocumentScanner, "${state.documents.size}", appText(R.string.stat_scans), Modifier.weight(1f)) { onOpenVault() }
                BentoStatCard(Icons.Rounded.Description, "${state.wordDocuments.size}", appText(R.string.stat_word), Modifier.weight(1f)) { onOpenVault() }
                BentoStatCard(Icons.Rounded.Layers, "$totalPages", appText(R.string.stat_pages), Modifier.weight(1f)) { onOpenVault() }
                BentoStatCard(Icons.Rounded.CloudOff, "0 KB", appText(R.string.stat_cloud), Modifier.weight(1f)) {}
            }
        }

        // Quick Actions Square Tile Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(appText(R.string.quick_actions), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onBackground)
                    Text(
                        text = appText(R.string.view_all),
                        style = MaterialTheme.typography.labelMedium,
                        color = OFFLINE_DOT_GREEN,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpenTools).padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SquareQuickAction(
                        label = appText(R.string.qa_whatsapp),
                        onClick = onOpenWhatsAppDirect,
                        modifier = Modifier.weight(1f),
                        iconContent = { WhatsAppIcon(size = 21.dp, tint = WHATSAPP_GREEN) },
                    )
                    SquareQuickAction(
                        label = appText(R.string.qa_word),
                        onClick = onOpenNewWordDoc,
                        modifier = Modifier.weight(1f),
                        iconContent = { MiniFileGlyph(kind = FileGlyphKind.DOCX, size = 24.dp) },
                    )
                    SquareQuickAction(
                        label = appText(R.string.qa_convert),
                        onClick = onOpenConvertHub,
                        modifier = Modifier.weight(1f),
                        iconContent = { Icon(Icons.Rounded.SwapHoriz, null, tint = scheme.onSurface, modifier = Modifier.size(21.dp)) },
                    )
                    SquareQuickAction(
                        label = appText(R.string.qa_compress),
                        onClick = onOpenCompressionLab,
                        modifier = Modifier.weight(1f),
                        iconContent = { MiniFileGlyph(kind = FileGlyphKind.ZIP, size = 24.dp) },
                    )
                    SquareQuickAction(
                        label = appText(R.string.qa_idcard),
                        onClick = onOpenIdCardStudio,
                        modifier = Modifier.weight(1f),
                        iconContent = { Icon(Icons.Rounded.Badge, null, tint = scheme.onSurface, modifier = Modifier.size(21.dp)) },
                    )
                }
            }
        }

        // Recent Documents Header + Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(appText(R.string.recent_documents), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onBackground)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    val allCount = state.documents.size + state.wordDocuments.size
                    RecentFilterChip("All ($allCount)", recentFilter == 0) { recentFilter = 0 }
                    RecentFilterChip("Word (${state.wordDocuments.size})", recentFilter == 1) { recentFilter = 1 }
                    RecentFilterChip("Scans (${state.documents.size})", recentFilter == 2) { recentFilter = 2 }
                }
            }
        }

        if (recentItems.isEmpty()) {
            item {
                AuraHairlineCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("No documents yet", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tap Smart Scan or Word Studio above — everything saves offline inside your phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(recentItems, key = { it.key }) { entry ->
                when (entry) {
                    is RecentEntry.Word -> RecentDocRow(
                        title = "${entry.doc.title}.docx",
                        meta = "${entry.doc.wordCount()} words · ${entry.doc.estimatedPages()}p",
                        timestamp = formatRelativeTime(entry.doc.updatedAtMs),
                        badgeLabel = "DOCX",
                        badgeColor = Color(0xFF2563EB),
                        pinned = entry.doc.pinned,
                        locked = entry.doc.locked,
                        onOpen = { onOpenWordDoc(entry.doc) },
                        onTogglePin = { onTogglePinWord(entry.doc) },
                        onDelete = { onDeleteWord(entry.doc) },
                    )
                    is RecentEntry.Scan -> RecentDocRow(
                        title = entry.doc.title,
                        meta = "${entry.doc.mode.shortLabel} · ${entry.doc.pages.size}p",
                        timestamp = formatRelativeTime(entry.doc.updatedAtMs),
                        badgeLabel = "PDF",
                        badgeColor = Color(0xFFDC2626),
                        pinned = entry.doc.pinned,
                        locked = entry.doc.locked,
                        onOpen = { onOpenScanDoc(entry.doc) },
                        onTogglePin = { onTogglePinScan(entry.doc) },
                        onDelete = { onDeleteScan(entry.doc) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    AuraHairlineCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = scheme.onSurface, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun SquareQuickAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, scheme.outline.copy(alpha = 0.34f)),
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            iconContent()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun RecentFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.14f) else scheme.surfaceContainer,
        border = BorderStroke(0.85.dp, if (selected) OFFLINE_DOT_GREEN.copy(alpha = 0.72f) else scheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun RecentDocRow(
    title: String,
    meta: String,
    timestamp: String,
    badgeLabel: String,
    badgeColor: Color,
    pinned: Boolean,
    locked: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var menuOpen by remember { mutableStateOf(false) }

    AuraHairlineCard(onClick = onOpen) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FileTypeFoldBadge(label = badgeLabel, accentColor = badgeColor, locked = locked)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (pinned) Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = OFFLINE_DOT_GREEN, modifier = Modifier.size(12.dp))
                    if (locked) Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = scheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                }
                Text(meta, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
            }
            Spacer(Modifier.width(6.dp))
            Text(timestamp, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = scheme.onSurfaceVariant, maxLines = 1)
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (pinned) "Unpin" else "Pin to Top") },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                        onClick = { menuOpen = false; onTogglePin() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
    }
}
