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
import com.example.focusguardmobile.data.local.dao.AccessEventDao
import com.example.focusguardmobile.data.local.dao.DigestDao
import com.example.focusguardmobile.data.local.dao.PendingRuleChangeDao
import com.example.focusguardmobile.data.local.dao.RuleDao
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.dao.RecentAppDao
import com.example.focusguardmobile.data.local.entity.AccessEvent
import com.example.focusguardmobile.data.local.entity.DigestNotification
import com.example.focusguardmobile.data.local.entity.PendingRuleChange
import com.example.focusguardmobile.data.local.entity.RecentAppEntity

@Database(
    entities = [
        PinnedAppEntity::class,
        RuleEntity::class,
        RecentAppEntity::class,
        AccessEvent::class,
        PendingRuleChange::class,
        DigestNotification::class
    ],
    version = 5,
    // schemas/ folder keeps every version as JSON: needed for migration tests and code review
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase: RoomDatabase(){
    abstract fun pinnedAppDao(): PinnedAppDao
    abstract fun ruleDao() : RuleDao
    abstract fun recentAppDao(): RecentAppDao
    abstract fun accessEventDao(): AccessEventDao
    abstract fun pendingRuleChangeDao(): PendingRuleChangeDao
    abstract fun digestDao(): DigestDao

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

        private val MIGRATION_3_4 = object : Migration(3,4) {
            override fun migrate(db: SupportSQLiteDatabase){
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `access_events` (" +
                    "`id` TEXT NOT NULL, " +
                    "`packageName` TEXT NOT NULL, " +
                    "`time` INTEGER NOT NULL, " +
                    "`typeOfState` TEXT NOT NULL, " +
                    "`ruleMode` TEXT NOT NULL, " +
                    "`isSent` INTEGER NOT NULL, " +
                    "`delaySeconds` INTEGER, " +
                    "`waitedSeconds` INTEGER, " +
                    "`replacementPackage` TEXT, " +
                    "PRIMARY KEY(`id`))"
                )
            }
        }

        // v4 -> v5:
        // 1) rules lose the unused pendingMode / pendingEffectiveTime columns. SQLite can't drop
        //    columns on old Android versions, so the table is rebuilt: new table -> copy -> swap.
        // 2) new tables for delayed relaxations and the notification digest.
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rules_new` (" +
                        "`packageName` TEXT NOT NULL, " +
                        "`mode` TEXT NOT NULL, " +
                        "`delaySeconds` INTEGER NOT NULL, " +
                        "`windowStart` TEXT, " +
                        "`windowEnd` TEXT, " +
                        "`replacementPackage` TEXT, " +
                        "`dailyLimitMinutes` INTEGER, " +
                        "PRIMARY KEY(`packageName`))"
                )
                db.execSQL(
                    "INSERT INTO `rules_new` (packageName, mode, delaySeconds, windowStart, windowEnd, replacementPackage, dailyLimitMinutes) " +
                        "SELECT packageName, mode, delaySeconds, windowStart, windowEnd, replacementPackage, dailyLimitMinutes FROM `rules`"
                )
                db.execSQL("DROP TABLE `rules`")
                db.execSQL("ALTER TABLE `rules_new` RENAME TO `rules`")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_rule_changes` (" +
                        "`packageName` TEXT NOT NULL, " +
                        "`deleteRule` INTEGER NOT NULL, " +
                        "`mode` TEXT NOT NULL, " +
                        "`delaySeconds` INTEGER NOT NULL, " +
                        "`windowStart` TEXT, " +
                        "`windowEnd` TEXT, " +
                        "`replacementPackage` TEXT, " +
                        "`dailyLimitMinutes` INTEGER, " +
                        "`requestedAt` INTEGER NOT NULL, " +
                        "`effectiveAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`packageName`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `digest_notifications` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`packageName` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`postedAt` INTEGER NOT NULL, " +
                        "`delivered` INTEGER NOT NULL)"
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
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    // Only the very first test version (v1) has no migration path.
                    // Every newer version must migrate: user data is never silently wiped.
                    .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
