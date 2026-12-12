package com.example.focusguardmobile.domain

import java.util.Locale

/**
 * Access window inside one day, in minutes from midnight: [startMinute, endMinute).
 * A window may cross midnight (22:00–01:00): then start > end.
 * Stored in Room as two "HH:mm" strings (RuleEntity.windowStart / windowEnd).
 */
data class TimeWindow(val startMinute: Int, val endMinute: Int) {

    fun contains(minuteOfDay: Int): Boolean =
        if (startMinute <= endMinute) minuteOfDay in startMinute until endMinute
        else minuteOfDay >= startMinute || minuteOfDay < endMinute

    val startText: String get() = formatMinute(startMinute)
    val endText: String get() = formatMinute(endMinute)

    companion object {
        const val MINUTES_PER_DAY = 24 * 60

        /** Both strings must be valid "HH:mm" and differ, otherwise there is no window. */
        fun parse(start: String?, end: String?): TimeWindow? {
            val s = parseMinute(start) ?: return null
            val e = parseMinute(end) ?: return null
            if (s == e) return null
            return TimeWindow(s, e)
        }

        fun parseMinute(text: String?): Int? {
            if (text == null) return null
            val parts = text.split(":")
            if (parts.size != 2) return null
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            if (h !in 0..23 || m !in 0..59) return null
            return h * 60 + m
        }

        fun formatMinute(minute: Int): String =
            String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)
    }
}
