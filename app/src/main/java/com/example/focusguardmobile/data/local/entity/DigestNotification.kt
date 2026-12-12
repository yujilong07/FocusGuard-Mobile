package com.example.focusguardmobile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A notification caught by the digest listener and held back until the next delivery hour. */
@Entity(tableName = "digest_notifications")
data class DigestNotification(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packageName: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    val delivered: Boolean = false
)
