package com.example.focusguardmobile.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.focusguardmobile.data.local.dao.PinnedAppDao
import com.example.focusguardmobile.data.local.entity.PinnedAppEntity
import android.content.Context
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.focusguardmobile.data.local.dao.RuleDao
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.dao.RecentAppDao
import com.example.focusguardmobile.data.local.entity.RecentAppEntity

@Database(
    entities = [PinnedAppEntity::class, RuleEntity::class, RecentAppEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase: RoomDatabase(){
    abstract fun pinnedAppDao(): PinnedAppDao
    abstract fun ruleDao() : RuleDao
    abstract fun recentAppDao(): RecentAppDao
    companion object{
        // v2 -> v3: new table for recently opened apps; existing data is kept
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recent_apps` (" +
                        "`packageName` TEXT NOT NULL, " +
                        "`lastOpenedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`packageName`))"
                )
            }
        }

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
                    "focus_guard_database")
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}