package com.example.focusguardmobile.digest

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.focusguardmobile.data.AppPrefs
import com.example.focusguardmobile.data.AppRepository
import com.example.focusguardmobile.notifications.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Plans the next digest delivery with AlarmManager.
 * An inexact window (±10 min) is enough for a digest and needs no special "exact alarm"
 * permission; the system can batch it with other alarms, which saves battery.
 */
object DigestScheduler {

    private const val WINDOW_MILLIS = 10 * 60 * 1000L

    /** The first chosen hour after [now] (today or tomorrow), or null if no hours are chosen. */
    fun nextDelivery(hours: Set<Int>, now: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        if (hours.isEmpty()) return null
        val sorted = hours.sorted()
        val today = now.toLocalDate()
        return sorted.map { today.atTime(it, 0) }.firstOrNull { it.isAfter(now) }
            ?: today.plusDays(1).atTime(sorted.first(), 0)
    }

    fun scheduleNext(context: Context) {
        val prefs = AppPrefs(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = alarmIntent(context)
        val next = nextDelivery(prefs.digestHours)
        if (next == null || prefs.digestPackages.isEmpty()) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, millis, WINDOW_MILLIS, pendingIntent)
    }

    /** Posts the summary of everything collected so far. Used by the alarm and the "now" button. */
    suspend fun deliverNow(context: Context) {
        val repository = AppRepository(context)
        val items = repository.takePendingDigest()
        Notifications.showDigest(context, items) { repository.labelFor(it) }
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, DigestAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/** Fired by the alarm: deliver the digest and plan the next one. */
class DigestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        // goAsync(): keep the receiver alive while the database work runs in the background
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DigestScheduler.deliverNow(appContext)
                DigestScheduler.scheduleNext(appContext)
            } finally {
                result.finish()
            }
        }
    }
}

/** Alarms are wiped by a reboot, so they are planned again once the phone has started. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            DigestScheduler.scheduleNext(context.applicationContext)
        }
    }
}
