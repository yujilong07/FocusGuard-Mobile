package com.example.focusguardmobile.domain

import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode

/**
 * Settings asymmetry (spec, philosophy #3): making a rule stricter applies at once,
 * making it looser only after a delay (24 h).
 *
 * "Stricter or equal" is checked minute by minute over a whole day: at no minute may the
 * new rule give easier access than the old one. Anything ambiguous counts as a relaxation:
 * it's safer to make the user wait than to let an impulse slip through.
 */
object RuleStrictness {

    const val RELAX_DELAY_MILLIS = 24 * 60 * 60 * 1000L

    // How hard it is to open the app at a given minute.
    private const val OPEN = 0
    private const val DELAY = 1
    private const val BLOCK = 2

    private data class Friction(val level: Int, val delaySeconds: Int = 0)

    /** old == null: a new rule (always stricter). new == null: deleting a rule (always looser). */
    fun isStricterOrEqual(old: RuleEntity?, new: RuleEntity?): Boolean {
        if (old == null) return true
        if (new == null) return false

        val oldWindow = TimeWindow.parse(old.windowStart, old.windowEnd)
        val newWindow = TimeWindow.parse(new.windowStart, new.windowEnd)

        for (minute in 0 until TimeWindow.MINUTES_PER_DAY) {
            val before = friction(old, oldWindow, minute)
            val after = friction(new, newWindow, minute)
            if (after.level < before.level) return false
            if (after.level == DELAY && before.level == DELAY && after.delaySeconds < before.delaySeconds) {
                return false
            }
        }

        // Limit: removing it or making it longer is a relaxation.
        val oldLimit = old.dailyLimitMinutes
        val newLimit = new.dailyLimitMinutes
        if (oldLimit != null && (newLimit == null || newLimit > oldLimit)) return false

        // REMINDER only notifies about the limit, other modes block on it.
        // Switching a limited rule to REMINDER turns "block" into "notify" -> relaxation.
        if (oldLimit != null && old.mode != RuleMode.REMINDER && new.mode == RuleMode.REMINDER) return false

        return true
    }

    private fun friction(rule: RuleEntity, window: TimeWindow?, minute: Int): Friction {
        if (window != null && !window.contains(minute)) return Friction(BLOCK)
        return when (rule.mode) {
            RuleMode.REMINDER -> Friction(OPEN)
            RuleMode.DELAY -> Friction(DELAY, rule.delaySeconds)
            RuleMode.BLOCKED -> if (window == null) Friction(BLOCK) else Friction(OPEN)
        }
    }
}
