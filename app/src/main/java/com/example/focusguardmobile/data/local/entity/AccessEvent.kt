package com.example.focusguardmobile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AccessState {
    ATTEMPTED,          // tapped an app that has a rule
    DECLINED_ON_DELAY,  // left the waiting screen (back / home / "Повернутись") — voluntary refusal
    DECLINED_ON_BLOCK,  // left the block screen — no choice was possible
    OPENED,             // app actually started (after the timer, or instantly in REMINDER mode)
    REPLACEMENT_OPENED, // opened the replacement app from the block screen
    LIMIT_REACHED       // REMINDER mode: daily limit notification was shown
}

// Append-only journal: rows are only inserted, never edited (except isSent).
@Entity(tableName = "access_events")
data class AccessEvent(
    @PrimaryKey
    val id: String,                          // UUID generated on the phone
    val packageName: String,
    val time: Long,                          // System.currentTimeMillis()
    val typeOfState: AccessState,
    val ruleMode: RuleMode,                  // snapshot of the rule at the moment of the event
    val isSent: Boolean = false,             // true only after the server confirmed
    val delaySeconds: Int? = null,           // snapshot: delay length set in the rule (DELAY only)
    val waitedSeconds: Int? = null,          // how long the user waited before refusing / opening
    val replacementPackage: String? = null   // only for REPLACEMENT_OPENED
)
