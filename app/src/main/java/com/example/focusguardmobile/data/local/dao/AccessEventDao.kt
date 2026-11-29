package com.example.focusguardmobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import com.example.focusguardmobile.data.local.entity.AccessEvent

@Dao
interface AccessEventDao{
    @Insert
    suspend fun insertAccessEvent(event: AccessEvent)
}