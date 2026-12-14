package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "thikr_items")
data class ThikrItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val translation: String = "",
    val countTarget: Int = 3,
    val currentCount: Int = 0,
    val category: String, // "morning", "evening", "after_prayer", "custom_sibha"
    val isCompleted: Boolean = false
)
