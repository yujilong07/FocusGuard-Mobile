package com.example.focusguardmobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.focusguardmobile.data.local.entity.AccessEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface AccessEventDao{
    @Insert
    suspend fun insertAccessEvent(event: AccessEvent)

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<AccessEvent>)

    @Query("SELECT * FROM access_events WHERE isSent = 0 ORDER BY time ASC")
    suspend fun getUnsentEvents(): List<AccessEvent>

    @Query("UPDATE access_events SET isSent = 1 WHERE id IN (:ids)")
    suspend fun markEventsAsSent(ids: List<String>)

    @Query("SELECT * FROM access_events ORDER BY time DESC")
    suspend fun getAllEvents(): List<AccessEvent>

    @Query("SELECT COUNT(*) FROM access_events WHERE typeOfState = 'DECLINED_ON_DELAY' AND time >= :startOfDay")
    fun getDeclinedOnDelay(startOfDay: Long): Flow<Int>

    /** All events since [since], oldest first: source for the home cards and the weekly report. */
    @Query("SELECT * FROM access_events WHERE time >= :since ORDER BY time")
    fun observeSince(since: Long): Flow<List<AccessEvent>>

    /**
     * Last time a restricted app was really opened (REMINDER rules don't count:
     * they never stop you). Basis for the "days without" streak.
     */
    @Query("SELECT MAX(time) FROM access_events WHERE typeOfState = 'OPENED' AND ruleMode != 'REMINDER'")
    fun observeLastStrictOpen(): Flow<Long?>
}
