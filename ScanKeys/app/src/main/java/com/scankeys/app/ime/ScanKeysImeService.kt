package com.scankeys.app.ime

import android.Manifest
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.scankeys.app.data.ScanHistoryDao
import com.scankeys.app.data.ScanHistoryDatabase
import com.scankeys.app.data.ScanHistoryEntity
import com.scankeys.app.ui.components.HistorySheet
import com.scankeys.app.ui.components.NumpadKeyboard
import com.scankeys.app.ui.components.QwertyKeyboard
import com.scankeys.app.ui.components.SymbolsKeyboard
import com.scankeys.app.ui.components.TopUtilityBar
import com.scankeys.app.ui.scanner.InlineScannerPanel
import com.scankeys.app.ui.theme.ScanKeysColors
import com.scankeys.app.ui.theme.ScanKeysTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ScanKeys InputMethodService implementing LifecycleOwner, ViewModelStoreOwner,
 * and SavedStateRegistryOwner so Jetpack Compose and CameraX bind cleanly.
 */
class ScanKeysImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var actionHandler: ImeActionHandler
    private lateinit var scanHistoryDao: ScanHistoryDao

    private val _uiState = MutableStateFlow(KeyboardUiState())
    val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        actionHandler = ImeActionHandler(this)
        scanHistoryDao = ScanHistoryDatabase.getInstance(this).scanHistoryDao()

        observeLocalHistory()
        refreshCameraPermission()
    }

    override fun onCreateInputView(): View {
        // Attach lifecycle owners to the IME window's decorView for Compose & CameraX
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@ScanKeysImeService)
            setViewTreeViewModelStoreOwner(this@ScanKeysImeService)
            setViewTreeSavedStateRegistryOwner(this@ScanKeysImeService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setContent {
                ScanKeysTheme {
                    val state by uiState.collectAsState()
                    ScanKeysImeContent(state = state)
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        refreshCameraPermission()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        // Release camera and turn off torch immediately when the keyboard hides
        _uiState.update {
            it.copy(
                mode = if (it.mode == KeyboardMode.SCANNER) KeyboardMode.TYPING else it.mode,
                flashlightEnabled = false,
                pendingManualCode = null
            )
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
    }

    private fun observeLocalHistory() {
        serviceScope.launch {
            scanHistoryDao.observeRecentScans().collect { history ->
                _uiState.update { it.copy(scanHistory = history) }
            }
        }
    }

    private fun refreshCameraPermission() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        _uiState.update { it.copy(hasCameraPermission = granted) }
    }

    private fun toggleScannerMode() {
        refreshCameraPermission()
        _uiState.update { state ->
            val nextMode = if (state.mode == KeyboardMode.SCANNER) {
                KeyboardMode.TYPING
            } else {
                KeyboardMode.SCANNER
            }
            state.copy(
                mode = nextMode,
                flashlightEnabled = if (nextMode != KeyboardMode.SCANNER) false else state.flashlightEnabled,
                pendingManualCode = null
            )
        }
    }

    private fun toggleManualScanMode() {
        _uiState.update { state ->
            state.copy(
                isManualScanMode = !state.isManualScanMode,
                pendingManualCode = null
            )
        }
        actionHandler.triggerHaptic(isScanSuccess = false)
    }

    private fun toggleHistoryMode() {
        _uiState.update { state ->
            val nextMode = if (state.mode == KeyboardMode.HISTORY) {
                KeyboardMode.TYPING
            } else {
                KeyboardMode.HISTORY
            }
            state.copy(mode = nextMode, flashlightEnabled = false)
        }
    }

    private fun toggleSymbolsMode() {
        _uiState.update { state ->
            val nextMode = if (state.mode == KeyboardMode.SYMBOLS) {
                KeyboardMode.TYPING
            } else {
                KeyboardMode.SYMBOLS
            }
            state.copy(
                mode = nextMode,
                symbolPage = SymbolPage.PRIMARY,
                flashlightEnabled = false
            )
        }
        actionHandler.triggerHaptic(isScanSuccess = false)
    }

    private fun openNumpadMode() {
        _uiState.update {
            it.copy(
                mode = KeyboardMode.NUMPAD,
                flashlightEnabled = false
            )
        }
        actionHandler.triggerHaptic(isScanSuccess = false)
    }

    private fun onShiftTapped() {
        _uiState.update { state ->
            val nextShift = when (state.shiftState) {
                ShiftState.OFF -> ShiftState.ON
                ShiftState.ON -> ShiftState.CAPS_LOCK
                ShiftState.CAPS_LOCK -> ShiftState.OFF
            }
            state.copy(shiftState = nextShift)
        }
        actionHandler.triggerHaptic(isScanSuccess = false)
    }

    private fun onCharacterTyped(char: String) {
        val state = _uiState.value
        val output = if (state.shiftState != ShiftState.OFF) {
            char.uppercase()
        } else {
            char.lowercase()
        }
        actionHandler.commitText(output)

        if (state.shiftState == ShiftState.ON) {
            _uiState.update { it.copy(shiftState = ShiftState.OFF) }
        }
    }

    private fun onAutoBarcodeDetected(rawValue: String, formatLabel: String) {
        commitScannedCode(rawValue, formatLabel)
    }

    private fun onManualTargetChanged(rawValue: String?, formatLabel: String?) {
        _uiState.update {
            it.copy(
                pendingManualCode = rawValue,
                pendingManualFormat = formatLabel ?: "BARCODE"
            )
        }
    }

    private fun onManualCapture() {
        val state = _uiState.value
        val code = state.pendingManualCode?.takeIf { it.isNotBlank() } ?: return
        commitScannedCode(code, state.pendingManualFormat)
    }

    private fun commitScannedCode(rawValue: String, formatLabel: String) {
        if (rawValue.isBlank()) return
        val state = _uiState.value

        actionHandler.triggerHaptic(isScanSuccess = true)
        actionHandler.commitText(rawValue, haptic = false)

        if (state.autoEnterEnabled) {
            actionHandler.performEnter(haptic = false)
            _uiState.update { it.copy(pendingManualCode = null) }
        } else {
            _uiState.update {
                it.copy(
                    mode = KeyboardMode.TYPING,
                    flashlightEnabled = false,
                    pendingManualCode = null
                )
            }
        }

        serviceScope.launch(Dispatchers.IO) {
            scanHistoryDao.insertAndTrim(
                ScanHistoryEntity(
                    content = rawValue,
                    formatLabel = formatLabel
                )
            )
        }
    }

    @Composable
    private fun ScanKeysImeContent(state: KeyboardUiState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScanKeysColors.Background)
                .navigationBarsPadding()
        ) {
            TopUtilityBar(
                isScannerActive = state.mode == KeyboardMode.SCANNER,
                isHistoryActive = state.mode == KeyboardMode.HISTORY,
                recentScans = state.scanHistory.take(10),
                onScanClick = ::toggleScannerMode,
                onRecentChipClick = { text ->
                    actionHandler.commitText(text)
                },
                onHistoryClick = ::toggleHistoryMode,
                onSettingsClick = {
                    actionHandler.openSettings()
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
            ) {
                when (state.mode) {
                    KeyboardMode.TYPING -> {
                        QwertyKeyboard(
                            shiftState = state.shiftState,
                            onCharacterClick = ::onCharacterTyped,
                            onDigitLongPress = { digit ->
                                actionHandler.commitText(digit)
                            },
                            onShiftClick = ::onShiftTapped,
                            onBackspaceClick = { actionHandler.deleteBackward() },
                            onSymbolsClick = ::toggleSymbolsMode,
                            onGlobeClick = { actionHandler.switchToNextIme() },
                            onSpaceClick = { actionHandler.commitText(" ") },
                            onCursorDrag = { steps -> actionHandler.moveCursor(steps) },
                            onEnterClick = { actionHandler.performEnter() }
                        )
                    }

                    KeyboardMode.SYMBOLS -> {
                        SymbolsKeyboard(
                            symbolPage = state.symbolPage,
                            onSymbolClick = { symbol -> actionHandler.commitText(symbol) },
                            onTogglePage = {
                                _uiState.update { current ->
                                    val nextPage = if (current.symbolPage == SymbolPage.PRIMARY) {
                                        SymbolPage.SECONDARY
                                    } else {
                                        SymbolPage.PRIMARY
                                    }
                                    current.copy(symbolPage = nextPage)
                                }
                                actionHandler.triggerHaptic(isScanSuccess = false)
                            },
                            onBackspaceClick = { actionHandler.deleteBackward() },
                            onAbcClick = ::toggleSymbolsMode,
                            onGlobeClick = { actionHandler.switchToNextIme() },
                            onNumpadClick = ::openNumpadMode,
                            onSpaceClick = { actionHandler.commitText(" ") },
                            onCursorDrag = { steps -> actionHandler.moveCursor(steps) },
                            onEnterClick = { actionHandler.performEnter() }
                        )
                    }

                    KeyboardMode.NUMPAD -> {
                        NumpadKeyboard(
                            onKeyClick = { key -> actionHandler.commitText(key) },
                            onAbcClick = {
                                _uiState.update { it.copy(mode = KeyboardMode.TYPING) }
                                actionHandler.triggerHaptic(isScanSuccess = false)
                            },
                            onSymbolsClick = {
                                _uiState.update {
                                    it.copy(
                                        mode = KeyboardMode.SYMBOLS,
                                        symbolPage = SymbolPage.PRIMARY
                                    )
                                }
                                actionHandler.triggerHaptic(isScanSuccess = false)
                            },
                            onBackspaceClick = { actionHandler.deleteBackward() },
                            onSpaceClick = { actionHandler.commitText(" ") },
                            onEnterClick = { actionHandler.performEnter() }
                        )
                    }

                    KeyboardMode.SCANNER -> {
                        InlineScannerPanel(
                            lifecycleOwner = this@ScanKeysImeService,
                            hasCameraPermission = state.hasCameraPermission,
                            autoEnterEnabled = state.autoEnterEnabled,
                            flashlightEnabled = state.flashlightEnabled,
                            isManualScanMode = state.isManualScanMode,
                            pendingManualCode = state.pendingManualCode,
                            onClose = {
                                _uiState.update {
                                    it.copy(
                                        mode = KeyboardMode.TYPING,
                                        flashlightEnabled = false,
                                        pendingManualCode = null
                                    )
                                }
                            },
                            onToggleAutoEnter = {
                                _uiState.update { it.copy(autoEnterEnabled = !it.autoEnterEnabled) }
                                actionHandler.triggerHaptic(isScanSuccess = false)
                            },
                            onToggleFlashlight = {
                                _uiState.update { it.copy(flashlightEnabled = !it.flashlightEnabled) }
                                actionHandler.triggerHaptic(isScanSuccess = false)
                            },
                            onToggleManualScanMode = ::toggleManualScanMode,
                            onManualCapture = ::onManualCapture,
                            onRequestPermission = { actionHandler.openSettings() },
                            onAutoBarcodeDetected = ::onAutoBarcodeDetected,
                            onManualTargetChanged = ::onManualTargetChanged
                        )
                    }

                    KeyboardMode.HISTORY -> {
                        HistorySheet(
                            items = state.scanHistory,
                            onItemClick = { item ->
                                actionHandler.commitText(item.content)
                            },
                            onDeleteItem = { item ->
                                serviceScope.launch(Dispatchers.IO) {
                                    scanHistoryDao.deleteById(item.id)
                                }
                            },
                            onClearAll = {
                                serviceScope.launch(Dispatchers.IO) {
                                    scanHistoryDao.clearAll()
                                }
                            },
                            onClose = {
                                _uiState.update { it.copy(mode = KeyboardMode.TYPING) }
                            }
                        )
                    }
                }
            }
        }
    }
}
