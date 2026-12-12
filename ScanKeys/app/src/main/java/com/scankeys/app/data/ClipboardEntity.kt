package com.scankeys.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for offline clipboard history and pinned snippets.
 */
@Entity(tableName = "clipboard_items")
data class ClipboardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val content: String,
    val isPinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
