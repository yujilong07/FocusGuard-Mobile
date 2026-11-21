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
    val windowStart: String? = null,
    val windowEnd: String? = null,
    val replacementPackage: String? = null,
    val pendingMode: RuleMode? = null,
    val pendingEffectiveTime: Long? = null,
    val dailyLimitMinutes: Int? = null
)