package com.likhith.auradocs.security

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.likhith.auradocs.MainActivity
import com.likhith.auradocs.R
import com.likhith.auradocs.data.AuraDocument

/**
 * 100% offline **Document Expiry Reminder** scheduler using [AlarmManager.setAndAllowWhileIdle]
 * (zero INTERNET permission, zero exact-alarm Play Store restriction).
 * Fires 30 days before expiry — or in 2 minutes if the date is already within 30 days.
 */
object ExpiryReminderScheduler {
    const val CHANNEL_ID = "auradocs_expiry"
    const val EXTRA_DOC_ID = "doc_id"
    const val EXTRA_DOC_TITLE = "doc_title"
    const val EXTRA_EXPIRY_MS = "expiry_ms"
    private const val THIRTY_DAYS_MS = 30L * 86_400_000L

    fun schedule(context: Context, doc: AuraDocument) {
        val expiryMs = doc.expiryDateMs ?: run {
            cancel(context, doc.id)
            return
        }
        ensureChannel(context)
        val now = System.currentTimeMillis()
        val triggerAt = (expiryMs - THIRTY_DAYS_MS).let { if (it <= now) now + 60_000L else it }
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ExpiryReminderReceiver::class.java).apply {
            putExtra(EXTRA_DOC_ID, doc.id)
            putExtra(EXTRA_DOC_TITLE, doc.title)
            putExtra(EXTRA_EXPIRY_MS, expiryMs)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            doc.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancel(context: Context, docId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ExpiryReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            docId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Document Expiry Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Offline alerts before your Passport, ID, or License expires."
            }
            nm.createNotificationChannel(ch)
        }
    }
}

class ExpiryReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ExpiryReminderScheduler.EXTRA_DOC_TITLE) ?: "Document"
        val docId = intent.getStringExtra(ExpiryReminderScheduler.EXTRA_DOC_ID) ?: "aura_doc"
        val expiryMs = intent.getLongExtra(ExpiryReminderScheduler.EXTRA_EXPIRY_MS, 0L)
        val daysLeft = ((expiryMs - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)

        ExpiryReminderScheduler.ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            docId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val body = if (daysLeft <= 0L) {
            "Your saved document is expiring today — renew it soon."
        } else {
            "Expires in $daysLeft day(s). Check AuraDocs to renew or update."
        }
        val notif = NotificationCompat.Builder(context, ExpiryReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$title expiring soon")
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(docId.hashCode(), notif) }
    }
}
