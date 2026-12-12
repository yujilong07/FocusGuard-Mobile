package com.example.focusguardmobile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RuleMode {
    BLOCKED,
    DELAY,
    REMINDER
}

@Entity(tableName = "rules")
data class RuleEntity (
    @PrimaryKey
    val packageName: String,
    val mode: RuleMode,
    val delaySeconds: Int,
    val windowStart: String? = null,        // "HH:mm", access window start (both or none)
    val windowEnd: String? = null,          // "HH:mm", access window end
    val replacementPackage: String? = null, // offered on the block screen
    val dailyLimitMinutes: Int? = null
)
// Relaxations waiting for 24 h live in a separate table: PendingRuleChange.
