package com.likhith.auradocs.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val PAGE_GUTTER = 18.dp
val OFFLINE_DOT_GREEN = Color(0xFF22C55E)

@Composable
fun AuraHairlineCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val cardMod = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Surface(
        modifier = cardMod,
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(0.85.dp, scheme.outline.copy(alpha = 0.34f)),
        content = content,
    )
}

@Composable
fun AuraModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) scheme.onSurface else scheme.surfaceContainer,
        animationSpec = tween(180),
        label = "pillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) scheme.surface else scheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "pillFg",
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(
            0.8.dp,
            if (selected) scheme.onSurface else scheme.outline.copy(alpha = 0.32f),
        ),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}

@Composable
fun AuraQuickActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = scheme.surfaceContainer,
        border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.30f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(15.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AuraStatBadge(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, scheme.outline.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AuraToolRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    AuraHairlineCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = scheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
fun PrivacyOfflinePill(label: String = "Local-First · Zero Cloud Uploads") {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = scheme.surfaceContainer,
        border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.30f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(OFFLINE_DOT_GREEN),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/**
 * Disciplined **5-slot floating dock** (`Home · Vault · [SCAN] · Tools · Settings`)
 * mirroring AuraMusic's detached OLED floating chrome with a raised center Scan button.
 */
@Composable
fun AuraFloatingDock(
    selectedTab: Int,
    items: List<Triple<Int, String, ImageVector>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val centerActionIdx = 2
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Detached sleek floating pill bar
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = scheme.surfaceContainer.copy(alpha = 0.96f),
            border = BorderStroke(0.85.dp, scheme.outline.copy(alpha = 0.40f)),
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { (idx, label, icon) ->
                    if (idx == centerActionIdx) {
                        Spacer(Modifier.width(68.dp))
                    } else {
                        val selected = selectedTab == idx
                        val tint by animateColorAsState(
                            targetValue = if (selected) OFFLINE_DOT_GREEN else scheme.onSurfaceVariant,
                            animationSpec = tween(160),
                            label = "dockTint",
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelect(idx) }
                                .padding(vertical = 4.dp),
                        ) {
                            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 16.dp else 0.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) OFFLINE_DOT_GREEN else Color.Transparent),
                            )
                        }
                    }
                }
            }
        }

        // Raised center circular Scan button (subtle disciplined emerald sheen, zero garish neon)
        val centerItem = items.firstOrNull { it.first == centerActionIdx }
        if (centerItem != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(62.dp)
                    .shadow(elevation = 12.dp, shape = CircleShape, ambientColor = OFFLINE_DOT_GREEN.copy(alpha = 0.45f), spotColor = OFFLINE_DOT_GREEN.copy(alpha = 0.55f))
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF22C55E), Color(0xFF15803D)),
                        ),
                    )
                    .clickable { onSelect(centerItem.first) },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(2.dp, scheme.background.copy(alpha = 0.85f)),
                    modifier = Modifier.size(62.dp),
                ) {}
                Icon(
                    imageVector = centerItem.third,
                    contentDescription = centerItem.second,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

/**
 * Crisp folded document micro-badge (`DOCX` blue, `PDF` crimson, `IMG` emerald)
 * giving instant scannability in Recent Documents while staying disciplined and classy.
 */
@Composable
fun FileTypeFoldBadge(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(width = 40.dp, height = 46.dp),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFF3F4F6),
        border = BorderStroke(0.6.dp, Color.Black.copy(alpha = 0.08f)),
    ) {
        Box {
            // Subtle folded corner triangle look
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(10.dp)
                    .background(Color(0xFFD1D5DB)),
            )
            // Crisp bottom color strip with type label
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor)
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diffDays = ((nowMs - timestampMs) / 86_400_000L).coerceAtLeast(0L)
    val timeFmt = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
    val dateFmt = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
    val date = java.util.Date(timestampMs)
    return when {
        diffDays == 0L -> "Today, ${timeFmt.format(date)}"
        diffDays == 1L -> "Yesterday"
        else -> dateFmt.format(date)
    }
}
