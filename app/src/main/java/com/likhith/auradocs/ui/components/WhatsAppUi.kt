package com.likhith.auradocs.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.likhith.auradocs.util.WhatsAppHelper

val WHATSAPP_GREEN = Color(0xFF25D366)

/**
 * Simple, crisp, dependency-free WhatsApp-style speech-bubble + phone glyph drawn in pure Canvas.
 */
@Composable
fun WhatsAppIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = WHATSAPP_GREEN,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.095f).coerceAtLeast(1.5f)

        // Speech bubble outline (circle arc with bottom-left tail)
        val pad = sw * 0.65f
        val bubble = Path().apply {
            arcTo(
                rect = Rect(pad, pad, w - pad, h - pad),
                startAngleDegrees = 148f,
                sweepAngleDegrees = 312f,
                forceMoveTo = true,
            )
            lineTo(w * 0.08f, h * 0.92f)
            close()
        }
        drawPath(
            path = bubble,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Simple minimal phone handset curve inside the bubble
        val phone = Path().apply {
            moveTo(w * 0.36f, h * 0.33f)
            cubicTo(
                w * 0.31f, h * 0.42f,
                w * 0.38f, h * 0.56f,
                w * 0.48f, h * 0.63f,
            )
            cubicTo(
                w * 0.56f, h * 0.68f,
                w * 0.64f, h * 0.68f,
                w * 0.68f, h * 0.62f,
            )
        }
        drawPath(
            path = phone,
            color = tint,
            style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Tiny handset tips
        drawCircle(color = tint, radius = sw * 0.58f, center = Offset(w * 0.38f, h * 0.33f))
        drawCircle(color = tint, radius = sw * 0.58f, center = Offset(w * 0.68f, h * 0.61f))
    }
}

/**
 * Clean dialog to **enter an unsaved phone number** and open a **WhatsApp chat**
 * OR **send the active PDF / exported file directly** without saving the contact.
 */
@Composable
fun WhatsAppDirectDialog(
    title: String = "WhatsApp Direct",
    subtitle: String = "Message or send files to any number without saving it to Contacts.",
    showMessageField: Boolean = true,
    allowSendWithoutNumber: Boolean = false,
    sendButtonLabel: String = "Send",
    onDismiss: () -> Unit,
    onSendToNumber: (phone: String, message: String) -> Unit,
    onSendToAnyChat: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val defaultCc = remember { WhatsAppHelper.getDefaultCountryCode(context) }
    val recents = remember { WhatsAppHelper.getRecentNumbers(context) }

    var phone by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val isValid = WhatsAppHelper.normalizePhone(phone, defaultCc) != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WhatsAppIcon(size = 24.dp, tint = WHATSAPP_GREEN)
                Text(title, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(16) },
                    label = { Text("Phone number (default +$defaultCc)") },
                    placeholder = { Text("e.g. 98765 43210") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (recents.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Recent numbers", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            recents.forEach { num ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = scheme.surfaceContainerHigh,
                                    border = BorderStroke(0.7.dp, scheme.outline.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { phone = num },
                                ) {
                                    Text(
                                        text = WhatsAppHelper.formatPhoneDisplay(num),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (showMessageField) {
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(240) },
                        label = { Text("Message (optional)") },
                        placeholder = { Text("Hi, sending my document...") },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendToNumber(phone, message) },
                enabled = isValid,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WHATSAPP_GREEN,
                    contentColor = Color.Black,
                ),
                modifier = Modifier.heightIn(min = 42.dp),
            ) {
                WhatsAppIcon(size = 17.dp, tint = Color.Black)
                Spacer(Modifier.width(6.dp))
                Text(sendButtonLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (allowSendWithoutNumber && onSendToAnyChat != null) {
                    TextButton(onClick = onSendToAnyChat) {
                        Text("Pick Chat")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}
