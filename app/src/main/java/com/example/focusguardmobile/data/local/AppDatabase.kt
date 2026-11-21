package com.example.focusguardmobile.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.focusguardmobile.data.local.dao.PinnedAppDao
import com.example.focusguardmobile.data.local.entity.PinnedAppEntity
import android.content.Context
import androidx.room.TypeConverters
import com.example.focusguardmobile.data.local.dao.RuleDao
import com.example.focusguardmobile.data.local.entity.RuleEntity

@Database(
    entities = [PinnedAppEntity::class, RuleEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase: RoomDatabase(){
    abstract fun pinnedAppDao(): PinnedAppDao
    abstract fun ruleDao() : RuleDao
    companion object{
        //singleton - only one connection to db
        //volatile says to cpu that instance is announced to all cores
        @Volatile
        //from the very beggining - there is no connection
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase{
            return INSTANCE ?: synchronized(this){
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "focus_guard_database").fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}