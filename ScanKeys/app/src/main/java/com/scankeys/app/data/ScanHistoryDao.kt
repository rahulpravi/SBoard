package com.scankeys.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for offline scan history queries.
 */
@Dao
abstract class ScanHistoryDao {

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 30")
    abstract fun observeRecentScans(): Flow<List<ScanHistoryEntity>>

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 1")
    abstract fun observeMostRecentScan(): Flow<ScanHistoryEntity?>

    @Query("DELETE FROM scan_history WHERE content = :content")
    abstract suspend fun deleteByContent(content: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertScan(scan: ScanHistoryEntity): Long

    @Query(
        """
        DELETE FROM scan_history
        WHERE id NOT IN (
            SELECT id FROM scan_history ORDER BY timestamp DESC LIMIT 30
        )
        """
    )
    abstract suspend fun trimToLatest30()

    /**
     * Deduplicates any existing entry with the same content, inserts the new scan
     * at the top, and enforces the 30-item local history cap atomically.
     */
    @Transaction
    open suspend fun insertAndTrim(scan: ScanHistoryEntity) {
        deleteByContent(scan.content)
        insertScan(scan)
        trimToLatest30()
    }

    @Query("DELETE FROM scan_history WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_history")
    abstract suspend fun clearAll()
}
