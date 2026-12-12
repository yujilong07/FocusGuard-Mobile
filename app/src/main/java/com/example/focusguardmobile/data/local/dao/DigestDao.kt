package com.example.focusguardmobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.focusguardmobile.data.local.entity.DigestNotification
import kotlinx.coroutines.flow.Flow

@Dao
interface DigestDao {
    @Insert
    suspend fun insert(notification: DigestNotification)

    /** Waiting for the next delivery, newest first. */
    @Query("SELECT * FROM digest_notifications WHERE delivered = 0 ORDER BY postedAt DESC")
    fun observePending(): Flow<List<DigestNotification>>

    @Query("SELECT * FROM digest_notifications WHERE delivered = 0 ORDER BY postedAt DESC")
    suspend fun getPending(): List<DigestNotification>

    /** Already delivered since [since], newest first: "the last digest". */
    @Query("SELECT * FROM digest_notifications WHERE delivered = 1 AND postedAt >= :since ORDER BY postedAt DESC")
    fun observeDeliveredSince(since: Long): Flow<List<DigestNotification>>

    @Query("UPDATE digest_notifications SET delivered = 1 WHERE id IN (:ids)")
    suspend fun markDelivered(ids: List<Long>)

    @Query("DELETE FROM digest_notifications WHERE postedAt < :before")
    suspend fun deleteOlderThan(before: Long)
}
