package com.example.community

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.NoticeCategory

/**
 * Manages public update & daily activity notifications so users are alerted
 * whenever new memorial updates, daily uploads, or admin announcements appear,
 * and can tap the notification to jump directly to the Public Daily Pages screen.
 */
object PublicNotificationHelper {

    const val CHANNEL_ID = "vasnubawans_public_updates"
    const val EXTRA_OPEN_PUBLIC_PAGE = "extra_open_public_page"
    const val EXTRA_TARGET_CATEGORY = "extra_target_category"

    private const val PREFS_NAME = "vasnubawans_notification_prefs"
    private const val KEY_ALERTS_ENABLED = "alerts_enabled"
    private const val KEY_LAST_SEEN_NOTICE_TS = "last_seen_notice_ts"
    private const val KEY_LAST_SEEN_ANNOUNCEMENT_TS = "last_seen_announcement_ts"

    private const val NOTIF_ID_NEW_NOTICE = 4001
    private const val NOTIF_ID_ADMIN_BROADCAST = 4002
    private const val NOTIF_ID_DAILY_DIGEST = 4003

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Public Updates & Daily Activity",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for new obituaries, cremations, ceremony notices, and daily community updates."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun areAlertsEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ALERTS_ENABLED, true)
    }

    fun setAlertsEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply()
    }

    fun notifyIfNewPublicNotice(context: Context, notices: List<PublicNotice>) {
        if (notices.isEmpty()) return
        val newest = notices.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: return
        val newestTs = newest.createdAt?.toDate()?.time ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeen = prefs.getLong(KEY_LAST_SEEN_NOTICE_TS, 0L)

        if (lastSeen == 0L) {
            // Seed baseline on first sync so old historical notices don't spam the user
            prefs.edit().putLong(KEY_LAST_SEEN_NOTICE_TS, newestTs).apply()
            return
        }

        if (newestTs > lastSeen) {
            prefs.edit().putLong(KEY_LAST_SEEN_NOTICE_TS, newestTs).apply()
            if (areAlertsEnabled(context)) {
                val categoryTitle = newest.resolvedCategory().displayTitle
                postNotification(
                    context = context,
                    notificationId = NOTIF_ID_NEW_NOTICE,
                    title = "New $categoryTitle Update",
                    body = "${newest.deceasedName} — Tap to view full details & post condolences on Public Daily Page.",
                    targetCategory = newest.resolvedCategory()
                )
            }
        }
    }

    fun notifyIfNewAdminAnnouncement(context: Context, config: AppLiveConfig) {
        if (!config.announcementActive || config.announcementMessage.isBlank()) return
        val updatedTs = config.updatedAt?.toDate()?.time ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeen = prefs.getLong(KEY_LAST_SEEN_ANNOUNCEMENT_TS, 0L)

        if (lastSeen == 0L) {
            prefs.edit().putLong(KEY_LAST_SEEN_ANNOUNCEMENT_TS, updatedTs).apply()
            return
        }

        if (updatedTs > lastSeen) {
            prefs.edit().putLong(KEY_LAST_SEEN_ANNOUNCEMENT_TS, updatedTs).apply()
            if (areAlertsEnabled(context)) {
                val title = config.announcementTitle.ifBlank { "Vasnubawans Asnas Jay Update" }
                postNotification(
                    context = context,
                    notificationId = NOTIF_ID_ADMIN_BROADCAST,
                    title = title,
                    body = config.announcementMessage,
                    targetCategory = null
                )
            }
        }
    }

    fun postDailyActivityDigest(
        context: Context,
        totalNotices: Int,
        todayNotices: Int
    ): Boolean {
        val body = when {
            todayNotices > 0 -> "$todayNotices new update${if (todayNotices == 1) "" else "s"} posted today ($totalNotices total across all 6 notice pages). Tap to read & comment."
            totalNotices > 0 -> "$totalNotices community updates available across all 6 pages. Tap to scroll daily activity."
            else -> "Daily public alerts are active. You will be notified as soon as new memorial notices are uploaded."
        }
        return postNotification(
            context = context,
            notificationId = NOTIF_ID_DAILY_DIGEST,
            title = "Vasnubawans Asnas Jay • Daily Activity",
            body = body,
            targetCategory = null
        )
    }

    fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        targetCategory: NoticeCategory?
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PUBLIC_PAGE, true)
            if (targetCategory != null) {
                putExtra(EXTRA_TARGET_CATEGORY, targetCategory.name)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.obitury_icon_clean)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
