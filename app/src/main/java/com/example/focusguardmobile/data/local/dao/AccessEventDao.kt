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
