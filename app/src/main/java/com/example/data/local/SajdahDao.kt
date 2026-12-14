package com.example.data.local

import androidx.room.*
import com.example.data.model.AppPreference
import com.example.data.model.ThikrItem
import com.example.data.model.CachedQuranVerse
import kotlinx.coroutines.flow.Flow

@Dao
interface SajdahDao {

    // Cached Quran Verses
    @Query("SELECT * FROM cached_quran_verses WHERE surahNumber = :surahNumber ORDER BY verseNumber ASC")
    suspend fun getCachedVersesForSurah(surahNumber: Int): List<CachedQuranVerse>

    @Query("DELETE FROM cached_quran_verses WHERE surahNumber = :surahNumber")
    suspend fun deleteCachedVersesForSurah(surahNumber: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedQuranVerses(verses: List<CachedQuranVerse>)

    // Thikr Items
    @Query("SELECT * FROM thikr_items ORDER BY id ASC")
    fun getAllThikrFlow(): Flow<List<ThikrItem>>

    @Query("SELECT * FROM thikr_items WHERE category = :category ORDER BY id ASC")
    fun getThikrByCategoryFlow(category: String): Flow<List<ThikrItem>>

    @Query("SELECT * FROM thikr_items WHERE category = :category ORDER BY id ASC")
    suspend fun getThikrByCategory(category: String): List<ThikrItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThikr(item: ThikrItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThikrs(items: List<ThikrItem>)

    @Update
    suspend fun updateThikr(item: ThikrItem)

    @Query("UPDATE thikr_items SET currentCount = 0, isCompleted = 0 WHERE category = :category")
    suspend fun resetThikrCounts(category: String)

    @Delete
    suspend fun deleteThikr(item: ThikrItem)

    // App Preferences
    @Query("SELECT * FROM app_preferences WHERE `key` = :key LIMIT 1")
    suspend fun getPreference(key: String): AppPreference?

    @Query("SELECT * FROM app_preferences WHERE `key` = :key LIMIT 1")
    fun getPreferenceFlow(key: String): Flow<AppPreference?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreference(preference: AppPreference)

    @Query("DELETE FROM app_preferences WHERE `key` = :key")
    suspend fun deletePreference(key: String)
}
