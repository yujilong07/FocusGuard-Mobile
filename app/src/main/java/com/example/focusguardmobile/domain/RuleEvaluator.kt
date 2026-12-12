package com.example.focusguardmobile.domain

import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode

/** Why the block screen is shown. */
enum class BlockReason {
    RULE,           // BLOCKED mode without an access window
    OUTSIDE_WINDOW, // the rule has a window and now is outside of it
    LIMIT_REACHED   // the daily limit is used up (DELAY / BLOCKED modes)
}

/** What should happen when the user tries to open an app. */
sealed interface AccessDecision {
    /** The app has no rule: just open it. */
    data object NoRule : AccessDecision

    /**
     * Open without a pause (REMINDER mode, or BLOCKED mode inside its window).
     * [limitExceeded] = the daily limit is already used up -> show a reminder notification.
     */
    data class Open(val limitExceeded: Boolean) : AccessDecision

    /** Show the waiting screen first. */
    data class Delay(val seconds: Int) : AccessDecision

    /** Show the block screen. [opensAtMinute] = when the window opens again (if known). */
    data class Block(val reason: BlockReason, val opensAtMinute: Int? = null) : AccessDecision
}

/**
 * The single place that decides "block or not". Pure logic: no Android, no database,
 * so it is covered by plain unit tests (see RuleEvaluatorTest).
 *
 * Semantics of a rule:
 * - an access window means "the app is available only inside these hours";
 *   outside of it the app is blocked regardless of the mode;
 * - inside the window (or always, if there is no window) the mode applies:
 *   REMINDER opens freely, DELAY shows the waiting screen,
 *   BLOCKED is "never" without a window and "freely, but only in the window" with one;
 * - the daily limit: REMINDER only notifies, DELAY and BLOCKED block for the rest of the day.
 */
object RuleEvaluator {

    fun evaluate(rule: RuleEntity?, minuteOfDay: Int, usedTodayMillis: Long?): AccessDecision {
        if (rule == null) return AccessDecision.NoRule

        val window = TimeWindow.parse(rule.windowStart, rule.windowEnd)
        if (window != null && !window.contains(minuteOfDay)) {
            return AccessDecision.Block(BlockReason.OUTSIDE_WINDOW, window.startMinute)
        }

        val limitMillis = rule.dailyLimitMinutes?.let { it * 60_000L }
        val limitExceeded = limitMillis != null && usedTodayMillis != null && usedTodayMillis >= limitMillis

        return when (rule.mode) {
            RuleMode.REMINDER -> AccessDecision.Open(limitExceeded)
            RuleMode.DELAY ->
                if (limitExceeded) AccessDecision.Block(BlockReason.LIMIT_REACHED)
                else AccessDecision.Delay(rule.delaySeconds)
            RuleMode.BLOCKED -> when {
                window == null -> AccessDecision.Block(BlockReason.RULE)
                limitExceeded -> AccessDecision.Block(BlockReason.LIMIT_REACHED)
                else -> AccessDecision.Open(limitExceeded = false)
            }
        }
    }
}
