package com.scankeys.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity storing user-typed words (English, Manglish, or custom terms)
 * learned locally on-device for offline autocomplete.
 */
@Entity(tableName = "learned_words")
data class LearnedWordEntity(
    @PrimaryKey
    val word: String,
    val count: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)
