package com.example.focusguardmobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.focusguardmobile.data.local.entity.PendingRuleChange
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingRuleChangeDao {
    @Query("SELECT * FROM pending_rule_changes")
    fun getAll(): Flow<List<PendingRuleChange>>

    @Query("SELECT * FROM pending_rule_changes WHERE effectiveAt <= :now")
    suspend fun getDue(now: Long): List<PendingRuleChange>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(change: PendingRuleChange)

    @Query("DELETE FROM pending_rule_changes WHERE packageName = :packageName")
    suspend fun delete(packageName: String)
}
