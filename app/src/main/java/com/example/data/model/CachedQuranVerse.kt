package com.example.data.model

import androidx.room.Entity

@Entity(tableName = "cached_quran_verses", primaryKeys = ["surahNumber", "verseNumber"])
data class CachedQuranVerse(
    val surahNumber: Int,
    val verseNumber: Int,
    val text: String,
    val translation: String,
    val audioUrl: String,
    val juz: Int = 1
)
