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
interface ScanHistoryDao {

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 30")
    fun observeRecentScans(): Flow<List<ScanHistoryEntity>>

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 1")
    fun observeMostRecentScan(): Flow<ScanHistoryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(scan: ScanHistoryEntity): Long

    @Query(
        """
        DELETE FROM scan_history
        WHERE id NOT IN (
            SELECT id FROM scan_history ORDER BY timestamp DESC LIMIT 30
        )
        """
    )
    suspend fun trimToLatest30()

    /**
     * Inserts a new scan and enforces the 30-item local history cap atomically.
     */
    @Transaction
    suspend fun insertAndTrim(scan: ScanHistoryEntity) {
        insertScan(scan)
        trimToLatest30()
    }

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_history")
    suspend fun clearAll()
}
