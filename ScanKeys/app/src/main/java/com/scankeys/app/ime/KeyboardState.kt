package com.scankeys.app.ime

import com.scankeys.app.data.ScanHistoryEntity

/**
 * Active panel displayed below the Top Utility Bar.
 */
enum class KeyboardMode {
    TYPING,
    SYMBOLS,
    NUMPAD,
    SCANNER,
    HISTORY
}

/**
 * Shift key state for QWERTY typing.
 */
enum class ShiftState {
    OFF,
    ON,
    CAPS_LOCK
}

/**
 * Sub-pages for the ?123 symbols layout.
 */
enum class SymbolPage {
    PRIMARY,
    SECONDARY
}

/**
 * Immutable UI state for the ScanKeys IME surface.
 */
data class KeyboardUiState(
    val mode: KeyboardMode = KeyboardMode.TYPING,
    val shiftState: ShiftState = ShiftState.OFF,
    val symbolPage: SymbolPage = SymbolPage.PRIMARY,
    val scanHistory: List<ScanHistoryEntity> = emptyList(),
    val currentSuggestions: List<String> = emptyList(),
    val autoEnterEnabled: Boolean = false,
    val flashlightEnabled: Boolean = false,
    val isManualScanMode: Boolean = false,
    val pendingManualCode: String? = null,
    val pendingManualFormat: String = "BARCODE",
    val hasCameraPermission: Boolean = false
)
