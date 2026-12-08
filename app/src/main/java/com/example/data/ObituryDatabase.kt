package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NoticeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ObituryDatabase : RoomDatabase() {
    abstract fun noticeDao(): NoticeDao

    companion object {
        @Volatile
        private var INSTANCE: ObituryDatabase? = null

        fun getInstance(context: Context): ObituryDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ObituryDatabase::class.java,
                    "obitury_notices.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
