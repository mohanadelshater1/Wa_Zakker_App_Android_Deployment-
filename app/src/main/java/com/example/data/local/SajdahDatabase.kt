package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AppPreference
import com.example.data.model.ThikrItem
import com.example.data.model.CachedQuranVerse

@Database(entities = [ThikrItem::class, AppPreference::class, CachedQuranVerse::class], version = 3, exportSchema = false)
abstract class SajdahDatabase : RoomDatabase() {
    abstract fun sajdahDao(): SajdahDao

    companion object {
        @Volatile
        private var INSTANCE: SajdahDatabase? = null

        fun getDatabase(context: Context): SajdahDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE?.let { return it }
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SajdahDatabase::class.java,
                    "sajdah_database"
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
