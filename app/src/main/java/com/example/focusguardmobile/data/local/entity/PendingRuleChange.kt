package com.example.focusguardmobile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A relaxation of a rule that is not active yet (settings asymmetry: 24 h delay).
 * One row per app; a newer request replaces the older one.
 * [deleteRule] = true means "remove the rule completely", the other fields are then ignored.
 */
@Entity(tableName = "pending_rule_changes")
data class PendingRuleChange(
    @PrimaryKey
    val packageName: String,
    val deleteRule: Boolean,
    val mode: RuleMode,
    val delaySeconds: Int,
    val windowStart: String?,
    val windowEnd: String?,
    val replacementPackage: String?,
    val dailyLimitMinutes: Int?,
    val requestedAt: Long,   // System.currentTimeMillis()
    val effectiveAt: Long    // requestedAt + 24 h
) {
    /** The rule as it will be after the change, or null if the rule will be deleted. */
    fun toRule(): RuleEntity? = if (deleteRule) null else RuleEntity(
        packageName = packageName,
        mode = mode,
        delaySeconds = delaySeconds,
        windowStart = windowStart,
        windowEnd = windowEnd,
        replacementPackage = replacementPackage,
        dailyLimitMinutes = dailyLimitMinutes
    )

    companion object {
        fun update(rule: RuleEntity, now: Long, effectiveAt: Long) = PendingRuleChange(
            packageName = rule.packageName,
            deleteRule = false,
            mode = rule.mode,
            delaySeconds = rule.delaySeconds,
            windowStart = rule.windowStart,
            windowEnd = rule.windowEnd,
            replacementPackage = rule.replacementPackage,
            dailyLimitMinutes = rule.dailyLimitMinutes,
            requestedAt = now,
            effectiveAt = effectiveAt
        )

        fun deletion(current: RuleEntity, now: Long, effectiveAt: Long) =
            update(current, now, effectiveAt).copy(deleteRule = true)
    }
}
