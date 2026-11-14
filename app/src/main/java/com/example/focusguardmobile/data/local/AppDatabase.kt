package com.example.focusguardmobile.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.focusguardmobile.data.local.dao.PinnedAppDao
import com.example.focusguardmobile.data.local.entity.PinnedAppEntity
import android.content.Context
@Database(
    entities = [PinnedAppEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase: RoomDatabase(){
    abstract fun pinnedAppDao(): PinnedAppDao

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
                    "focus_guard_database").build()
                INSTANCE = instance
                instance
            }
        }
    }
}