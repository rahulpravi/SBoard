package com.scankeys.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * DAO for persisting and ranking locally learned words.
 */
@Dao
abstract class LearnedWordDao {

    @Query("SELECT * FROM learned_words ORDER BY count DESC, updatedAt DESC LIMIT 500")
    abstract suspend fun getTopLearnedWords(): List<LearnedWordEntity>

    @Query("SELECT * FROM learned_words WHERE word = :word LIMIT 1")
    abstract suspend fun findWord(word: String): LearnedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(entity: LearnedWordEntity)

    @Transaction
    open suspend fun recordWord(word: String, timestamp: Long) {
        val existing = findWord(word)
        val updated = if (existing == null) {
            LearnedWordEntity(word = word, count = 1, updatedAt = timestamp)
        } else {
            existing.copy(count = existing.count + 1, updatedAt = timestamp)
        }
        upsert(updated)
    }
}
