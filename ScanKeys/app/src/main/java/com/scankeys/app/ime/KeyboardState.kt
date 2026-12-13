package com.scankeys.app.ime

import com.scankeys.app.data.AiTone
import com.scankeys.app.data.ClipboardEntity
import com.scankeys.app.data.RecentScreenshot
import com.scankeys.app.data.ScanHistoryEntity

/**
 * Active panel displayed below the Top Utility Bar.
 */
enum class KeyboardMode {
    TYPING,
    SYMBOLS,
    NUMPAD,
    EMOJI,
    CLIPBOARD,
    QR_GENERATOR,
    AI_REWRITE,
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
 * Quick-tap extracted value chip produced by SmartQrParser for UPI or Wi-Fi QR payloads.
 */
data class SmartQrChip(
    val label: String,
    val value: String
)

/**
 * Snapshot of selected text or field text around the cursor for exact AI replacement.
 */
data class AiTargetSnapshot(
    val text: String,
    val isSelection: Boolean,
    val beforeLength: Int,
    val afterLength: Int
)

/**
 * Coordinates and label for the floating keypress preview bubble inside the IME root box.
 */
data class KeyPreviewState(
    val label: String,
    val anchorX: Float,
    val anchorY: Float,
    val keyWidth: Float
)

/**
 * Immutable UI state for the ScanKeys IME surface.
 */
data class KeyboardUiState(
    val mode: KeyboardMode = KeyboardMode.TYPING,
    val shiftState: ShiftState = ShiftState.OFF,
    val symbolPage: SymbolPage = SymbolPage.PRIMARY,
    val scanHistory: List<ScanHistoryEntity> = emptyList(),
    val clipboardItems: List<ClipboardEntity> = emptyList(),
    val currentSuggestions: List<String> = emptyList(),
    val smartQrChips: List<SmartQrChip> = emptyList(),
    val recentScreenshot: RecentScreenshot? = null,
    val reverseQrText: String? = null,
    val recentEmojis: List<String> = emptyList(),
    val aiTargetSnapshot: AiTargetSnapshot? = null,
    val aiSelectedTone: AiTone? = null,
    val aiRewrittenText: String? = null,
    val aiIsLoading: Boolean = false,
    val aiErrorMessage: String? = null,
    val autoEnterEnabled: Boolean = false,
    val flashlightEnabled: Boolean = false,
    val isManualScanMode: Boolean = false,
    val pendingManualCode: String? = null,
    val pendingManualFormat: String = "BARCODE",
    val hasCameraPermission: Boolean = false,
    val hasInputText: Boolean = false
)
