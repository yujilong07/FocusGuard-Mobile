package com.example.focusguardmobile.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.focusguardmobile.data.local.entity.RecentAppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentAppDao {
    @Query("SELECT * FROM recent_apps ORDER BY lastOpenedAt DESC LIMIT :limit")
    fun getRecentApps(limit: Int): Flow<List<RecentAppEntity>>

    // INSERT ... ON CONFLICT(packageName) DO UPDATE
    @Upsert
    suspend fun upsert(app: RecentAppEntity)
}
