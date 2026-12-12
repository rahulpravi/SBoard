package com.scankeys.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a single offline barcode or QR scan.
 * Stores up to the 30 most recent scans locally on-device.
 */
@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val content: String,
    val formatLabel: String,
    val timestamp: Long = System.currentTimeMillis()
)
