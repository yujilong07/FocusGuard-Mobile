package com.example.focusguardmobile.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.example.focusguardmobile.domain.ForegroundEvent
import com.example.focusguardmobile.domain.ForegroundInterval
import com.example.focusguardmobile.domain.UsageMath
import java.time.LocalDate
import java.time.ZoneId

/**
 * Screen time from the system (UsageStatsManager). Needs the special "Usage access" permission,
 * which the user grants by hand in system settings; without it every method returns null.
 */
class UsageRepository(context: Context) {

    private val appContext = context.applicationContext
    private val usageStats = appContext.getSystemService(UsageStatsManager::class.java)
    private val appOps = appContext.getSystemService(AppOpsManager::class.java)

    /** Packages that are not "using the phone": our launcher and the system UI. */
    val excludedFromScreenTime: Set<String> = setOf(appContext.packageName, "com.android.systemui", "android")

    @Suppress("DEPRECATION") // the replacements need API 36+, these work on every version we support
    fun hasPermission(): Boolean {
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Foreground intervals from [from] until now. Blocking call: use from Dispatchers.IO. */
    fun intervalsSince(from: Long): List<ForegroundInterval>? {
        if (!hasPermission()) return null
        val now = System.currentTimeMillis()
        val raw = usageStats.queryEvents(from, now) ?: return null
        val events = mutableListOf<ForegroundEvent>()
        val event = UsageEvents.Event()
        while (raw.hasNextEvent()) {
            raw.getNextEvent(event)
            val type = when (event.eventType) {
                EVENT_RESUMED -> ForegroundEvent.Type.RESUMED
                EVENT_PAUSED -> ForegroundEvent.Type.PAUSED
                EVENT_SCREEN_OFF, EVENT_SHUTDOWN -> ForegroundEvent.Type.SCREEN_OFF
                else -> null
            } ?: continue
            events += ForegroundEvent(event.packageName ?: "", type, event.timeStamp)
        }
        return UsageMath.intervals(events, from, now)
    }

    /** Milliseconds each app was on screen today. */
    fun usageTodayByPackage(): Map<String, Long>? {
        val start = startOfToday()
        val intervals = intervalsSince(start) ?: return null
        return UsageMath.totalsByPackage(intervals, start, System.currentTimeMillis())
    }

    /** null = no permission; 0 = the app wasn't opened today. */
    fun usageTodayFor(packageName: String): Long? = usageTodayByPackage()?.let { it[packageName] ?: 0L }

    /** Total screen time today, without our launcher. */
    fun screenTimeToday(): Long? {
        val start = startOfToday()
        val intervals = intervalsSince(start) ?: return null
        return UsageMath.total(intervals, start, System.currentTimeMillis(), excludedFromScreenTime)
    }

    companion object {
        // Raw values: the named constants differ between API levels (MOVE_TO_* vs ACTIVITY_*).
        private const val EVENT_RESUMED = 1      // ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
        private const val EVENT_PAUSED = 2       // ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
        private const val EVENT_SCREEN_OFF = 16  // SCREEN_NON_INTERACTIVE
        private const val EVENT_SHUTDOWN = 26    // DEVICE_SHUTDOWN

        fun startOfToday(): Long = startOfDay(LocalDate.now())

        fun startOfDay(date: LocalDate): Long =
            date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}
