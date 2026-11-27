package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        OfflineArticleEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EveDatabase : RoomDatabase() {
    abstract fun eveDao(): EveDao

    companion object {
        @Volatile
        private var INSTANCE: EveDatabase? = null

        fun getInstance(context: Context): EveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EveDatabase::class.java,
                    "eve_browser.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
