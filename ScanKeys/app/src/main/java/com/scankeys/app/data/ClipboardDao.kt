package com.scankeys.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * DAO for offline clipboard items and pinned snippets.
 * Keeps unlimited pinned items and caps unpinned items at 15.
 */
@Dao
abstract class ClipboardDao {

    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, timestamp DESC")
    abstract fun observeAll(): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_items WHERE content = :content LIMIT 1")
    abstract suspend fun findByContent(content: String): ClipboardEntity?

    @Query("DELETE FROM clipboard_items WHERE content = :content")
    abstract suspend fun deleteByContent(content: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(item: ClipboardEntity): Long

    @Query("UPDATE clipboard_items SET isPinned = :isPinned WHERE id = :id")
    abstract suspend fun setPinned(id: Long, isPinned: Boolean)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    abstract suspend fun clearUnpinned()

    @Query(
        """
        DELETE FROM clipboard_items
        WHERE isPinned = 0
        AND id NOT IN (
            SELECT id FROM clipboard_items
            WHERE isPinned = 0
            ORDER BY timestamp DESC
            LIMIT 15
        )
        """
    )
    abstract suspend fun trimUnpinnedTo15()

    /**
     * Deduplicates copied text while preserving existing pin status and capping unpinned clips at 15.
     */
    @Transaction
    open suspend fun upsertClip(content: String, timestamp: Long) {
        val wasPinned = findByContent(content)?.isPinned ?: false
        deleteByContent(content)
        insert(
            ClipboardEntity(
                content = content,
                isPinned = wasPinned,
                timestamp = timestamp
            )
        )
        trimUnpinnedTo15()
    }
}
