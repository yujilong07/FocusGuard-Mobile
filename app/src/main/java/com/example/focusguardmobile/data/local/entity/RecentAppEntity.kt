package com.example.focusguardmobile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// One row per app; lastOpenedAt is overwritten on every launch,
// so the table never grows beyond the number of installed apps.
@Entity(tableName = "recent_apps")
data class RecentAppEntity(
    @PrimaryKey
    val packageName: String,
    val lastOpenedAt: Long
)
