package com.example.focusguardmobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.focusguardmobile.data.local.entity.RuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RuleDao{
    @Query("SELECT * FROM rules")
    fun getAllRules(): Flow<List<RuleEntity>>

    @Query("SELECT * FROM rules")
    suspend fun getRulesList(): List<RuleEntity>

    @Query("SELECT * FROM rules WHERE packageName= :packageName")
    suspend fun getRuleForPackage(packageName: String) : RuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: RuleEntity)

    @Query("DELETE FROM rules WHERE packageName = :packageName")
    suspend fun deleteRule(packageName: String)
}