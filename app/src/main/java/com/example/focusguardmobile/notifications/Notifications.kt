package com.example.focusguardmobile.notifications

import android.Manifest
import android.annotation.SuppressLint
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
import com.example.focusguardmobile.MainActivity
import com.example.focusguardmobile.R
import com.example.focusguardmobile.data.local.entity.DigestNotification

/** All notifications FocusGuard shows itself: the limit reminder and the digest summary. */
object Notifications {

    private const val CHANNEL_LIMITS = "limits"
    private const val CHANNEL_DIGEST = "digest"
    private const val ID_DIGEST = 1000
    private const val ID_LIMIT_BASE = 2000

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_LIMITS, "Ліміти часу", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Нагадування, що денний ліміт застосунку вичерпано" }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DIGEST, "Дайджест сповіщень", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Зібрані сповіщення, доставлені пачкою у вибрані години" }
        )
    }

    fun showLimitReached(context: Context, appLabel: String, limitMinutes: Int) {
        if (!canPost(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_LIMITS)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle("$appLabel: ліміт на сьогодні вичерпано")
            .setContentText("Ви встановили $limitMinutes хв на день.")
            .setAutoCancel(true)
            .build()
        notifySafely(context, ID_LIMIT_BASE + (appLabel.hashCode() and 0xFFF), notification)
    }

    fun showDigest(context: Context, items: List<DigestNotification>, labelFor: (String) -> String) {
        if (items.isEmpty() || !canPost(context)) return
        ensureChannels(context)
        val apps = items.map { it.packageName }.distinct()
        val style = NotificationCompat.InboxStyle()
        items.take(6).forEach { item ->
            val text = listOf(item.title, item.text).filter { it.isNotBlank() }.joinToString(": ")
            style.addLine("${labelFor(item.packageName)} · $text")
        }
        if (items.size > 6) style.setSummaryText("і ще ${items.size - 6}")

        val openIntent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_DIGEST, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DIGEST)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle("Дайджест: ${items.size} ${plural(items.size)}")
            .setContentText(apps.joinToString(", ") { labelFor(it) })
            .setStyle(style)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        notifySafely(context, ID_DIGEST, notification)
    }

    // canPost() is checked by every caller before building the notification
    @SuppressLint("MissingPermission")
    private fun notifySafely(context: Context, id: Int, notification: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // permission was revoked between the check and the call: nothing to show
        }
    }

    // 1 / 2-4 сповіщення, 5+ сповіщень (11-14 always "сповіщень")
    private fun plural(n: Int): String {
        val mod10 = n % 10
        val mod100 = n % 100
        return if (mod10 in 1..4 && mod100 !in 11..14) "сповіщення" else "сповіщень"
    }
}
