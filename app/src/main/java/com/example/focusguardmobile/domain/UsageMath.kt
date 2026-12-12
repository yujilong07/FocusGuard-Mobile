package com.example.focusguardmobile.domain

/** One raw event from UsageStatsManager, already reduced to what we need. */
data class ForegroundEvent(val packageName: String, val type: Type, val time: Long) {
    enum class Type { RESUMED, PAUSED, SCREEN_OFF }
}

/** A continuous period when [packageName] was on screen. */
data class ForegroundInterval(val packageName: String, val start: Long, val end: Long)

/**
 * Turns the event stream into foreground intervals and sums them up.
 * Pure functions, tested in UsageMathTest.
 */
object UsageMath {

    /**
     * [events] must be sorted by time. [from] is where the query started: an app whose first
     * event is PAUSED was already open before [from], so its interval starts at [from].
     * An app still open at the end gets an interval up to [now].
     */
    fun intervals(events: List<ForegroundEvent>, from: Long, now: Long): List<ForegroundInterval> {
        val result = mutableListOf<ForegroundInterval>()
        val openSince = mutableMapOf<String, Long>()
        val seen = mutableSetOf<String>()

        for (e in events) {
            when (e.type) {
                ForegroundEvent.Type.RESUMED -> {
                    seen += e.packageName
                    // a second RESUMED (another activity of the same app) keeps the first start
                    openSince.putIfAbsent(e.packageName, e.time)
                }
                ForegroundEvent.Type.PAUSED -> {
                    val start = openSince.remove(e.packageName)
                        ?: if (e.packageName !in seen) from else null
                    seen += e.packageName
                    if (start != null && e.time > start) {
                        result += ForegroundInterval(e.packageName, start, e.time)
                    }
                }
                ForegroundEvent.Type.SCREEN_OFF -> {
                    // screen went dark: everything that was open is closed now
                    openSince.forEach { (pkg, start) ->
                        if (e.time > start) result += ForegroundInterval(pkg, start, e.time)
                    }
                    openSince.clear()
                }
            }
        }
        openSince.forEach { (pkg, start) ->
            if (now > start) result += ForegroundInterval(pkg, start, now)
        }
        return result
    }

    /** Milliseconds per package, counting only the part of each interval inside [rangeStart, rangeEnd). */
    fun totalsByPackage(
        intervals: List<ForegroundInterval>,
        rangeStart: Long,
        rangeEnd: Long
    ): Map<String, Long> {
        val totals = mutableMapOf<String, Long>()
        for (i in intervals) {
            val clipped = overlap(i, rangeStart, rangeEnd)
            if (clipped > 0) totals[i.packageName] = (totals[i.packageName] ?: 0L) + clipped
        }
        return totals
    }

    /** Sum of all apps except [excluded] (our own launcher, system UI). */
    fun total(
        intervals: List<ForegroundInterval>,
        rangeStart: Long,
        rangeEnd: Long,
        excluded: Set<String>
    ): Long = intervals
        .filter { it.packageName !in excluded }
        .sumOf { overlap(it, rangeStart, rangeEnd) }

    private fun overlap(i: ForegroundInterval, rangeStart: Long, rangeEnd: Long): Long =
        (minOf(i.end, rangeEnd) - maxOf(i.start, rangeStart)).coerceAtLeast(0L)
}
