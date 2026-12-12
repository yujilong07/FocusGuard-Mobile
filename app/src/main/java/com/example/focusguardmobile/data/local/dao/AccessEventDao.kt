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

    @Query("SELECT COUNT (*) from access_events WHERE typeOfState = 'DECLINED_ON_DELAY' AND time >= :startOfDay ")
    fun getDeclinedOnDelay(startOfDay: Long): Flow<Int>
}