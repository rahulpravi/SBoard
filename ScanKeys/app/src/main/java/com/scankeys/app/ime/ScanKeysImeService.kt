package com.scankeys.app.ime

import android.Manifest
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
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
import com.scankeys.app.data.AiConfig
import com.scankeys.app.data.AiRewriteClient
import com.scankeys.app.data.AiTone
import com.scankeys.app.data.ClipboardDao
import com.scankeys.app.data.LearnedWordDao
import com.scankeys.app.data.RecentScreenshot
import com.scankeys.app.data.RecentScreenshotHelper
import com.scankeys.app.data.ScanHistoryDao
import com.scankeys.app.data.ScanHistoryDatabase
import com.scankeys.app.data.ScanHistoryEntity
import com.scankeys.app.ui.components.AiRewritePanel
import com.scankeys.app.ui.components.ClipboardPanel
import com.scankeys.app.ui.components.EmojiPanel
import com.scankeys.app.ui.components.HistorySheet
import com.scankeys.app.ui.components.NumpadKeyboard
import com.scankeys.app.ui.components.QrGeneratorPanel
import com.scankeys.app.ui.components.QwertyKeyboard
import com.scankeys.app.ui.components.SymbolsKeyboard
import com.scankeys.app.ui.components.TopUtilityBar
import com.scankeys.app.ui.scanner.InlineScannerPanel
import com.scankeys.app.ui.scanner.SmartQrParser
import com.scankeys.app.ui.theme.KeyboardBaseTheme
import com.scankeys.app.ui.theme.SBoardTheme
import com.scankeys.app.ui.theme.SBoardThemeConfig
import com.scankeys.app.ui.theme.ScanKeysTheme
import com.scankeys.app.ui.theme.ThemePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * SBoard InputMethodService implementing LifecycleOwner, ViewModelStoreOwner,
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
    private lateinit var learnedWordDao: LearnedWordDao
    private lateinit var clipboardDao: ClipboardDao
    private lateinit var themePreferences: ThemePreferences
    private val offlineDictionary = OfflineDictionary()

    private val clipboardManager: ClipboardManager? by lazy {
        getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    private val primaryClipListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureClipboardClip()
    }

    @Volatile
    private var isClipboardListenerRegistered: Boolean = false

    @Volatile
    private var suppressNextSelectionSuggestions: Boolean = false

    private var aiRewriteJob: Job? = null
    private var screenshotCheckJob: Job? = null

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

        themePreferences = ThemePreferences.getInstance(this)
        actionHandler = ImeActionHandler(this, themePreferences.config)
        val database = ScanHistoryDatabase.getInstance(this)
        scanHistoryDao = database.scanHistoryDao()
        learnedWordDao = database.learnedWordDao()
        clipboardDao = database.clipboardDao()

        _uiState.update { it.copy(recentEmojis = themePreferences.getRecentEmojis()) }

        serviceScope.launch {
            offlineDictionary.load(applicationContext, learnedWordDao)
        }

        observeLocalHistory()
        observeClipboardItems()
        observeThemePreferences()
        refreshCameraPermission()
    }

    override fun onCreateInputView(): View {
        // Attach lifecycle owners to the IME window's decorView for Compose & CameraX
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }
        syncImeNavigationBar(themePreferences.config.value)

        return ComposeView(this).apply {
            actionHandler.inputView = this
            setViewTreeLifecycleOwner(this@ScanKeysImeService)
            setViewTreeViewModelStoreOwner(this@ScanKeysImeService)
            setViewTreeSavedStateRegistryOwner(this@ScanKeysImeService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setContent {
                val themeConfig by themePreferences.config.collectAsState()
                LaunchedEffect(themeConfig.baseTheme) {
                    syncImeNavigationBar(themeConfig)
                }
                ScanKeysTheme(config = themeConfig) {
                    val state by uiState.collectAsState()
                    ScanKeysImeContent(state = state, themeConfig = themeConfig)
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        themePreferences.refresh()
        syncImeNavigationBar(themePreferences.config.value)
        refreshCameraPermission()

        val typeClass = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        val initialMode = if (typeClass == InputType.TYPE_CLASS_NUMBER ||
            typeClass == InputType.TYPE_CLASS_PHONE
        ) {
            KeyboardMode.NUMPAD
        } else {
            KeyboardMode.TYPING
        }

        resetTransientUiState(initialMode)
        refreshHasInputText()
        updateAutoCapitalize()
        refreshRecentScreenshot(info)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd
        )
        if (suppressNextSelectionSuggestions) {
            suppressNextSelectionSuggestions = false
            clearSuggestions()
            refreshHasInputText()
            return
        }
        if (oldSelStart != newSelStart || oldSelEnd != newSelEnd) {
            if (_uiState.value.mode == KeyboardMode.TYPING ||
                _uiState.value.mode == KeyboardMode.SYMBOLS ||
                _uiState.value.mode == KeyboardMode.NUMPAD
            ) {
                refreshSuggestions()
            }
            updateAutoCapitalize()
        }
        refreshHasInputText()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        // Release camera, cancel background jobs, reset mode, and turn off torch when hiding
        screenshotCheckJob?.cancel()
        screenshotCheckJob = null
        resetTransientUiState(KeyboardMode.TYPING)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    private fun resetTransientUiState(targetMode: KeyboardMode) {
        aiRewriteJob?.cancel()
        aiRewriteJob = null
        _uiState.update {
            it.copy(
                mode = targetMode,
                symbolPage = SymbolPage.PRIMARY,
                flashlightEnabled = false,
                pendingManualCode = null,
                currentSuggestions = emptyList(),
                smartQrChips = emptyList(),
                recentScreenshot = null,
                aiTargetSnapshot = null,
                aiSelectedTone = null,
                aiRewrittenText = null,
                aiIsLoading = false,
                aiErrorMessage = null,
                hasInputText = false
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        aiRewriteJob?.cancel()
        screenshotCheckJob?.cancel()
        updateClipboardListener(enabled = false)
        actionHandler.release()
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

    private fun observeClipboardItems() {
        serviceScope.launch {
            clipboardDao.observeAll().collect { clips ->
                _uiState.update { it.copy(clipboardItems = clips) }
            }
        }
    }

    private fun syncImeNavigationBar(config: SBoardThemeConfig) {
        val imeWindow = window?.window ?: return
        @Suppress("DEPRECATION")
        imeWindow.navigationBarColor = config.baseTheme.background.toArgb()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            imeWindow.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(imeWindow, imeWindow.decorView).apply {
            isAppearanceLightNavigationBars = (config.baseTheme == KeyboardBaseTheme.WHITE)
        }
    }

    private fun observeThemePreferences() {
        serviceScope.launch {
            themePreferences.config.collect { config ->
                updateClipboardListener(enabled = config.enableClipboard)
                syncImeNavigationBar(config)

                _uiState.update { state ->
                    val nextMode = when {
                        state.mode == KeyboardMode.EMOJI && !config.enableEmojiPicker -> KeyboardMode.TYPING
                        state.mode == KeyboardMode.CLIPBOARD && !config.enableClipboard -> KeyboardMode.TYPING
                        state.mode == KeyboardMode.QR_GENERATOR && !config.enableReverseQr -> KeyboardMode.TYPING
                        state.mode == KeyboardMode.AI_REWRITE && !config.enableAiAssistant -> {
                            aiRewriteJob?.cancel()
                            aiRewriteJob = null
                            KeyboardMode.TYPING
                        }
                        else -> state.mode
                    }
                    state.copy(
                        mode = nextMode,
                        isManualScanMode = config.defaultManualScan,
                        currentSuggestions = if (config.enableWordSuggestions) {
                            state.currentSuggestions
                        } else {
                            emptyList()
                        },
                        smartQrChips = if (config.enableSmartQrParser) {
                            state.smartQrChips
                        } else {
                            emptyList()
                        },
                        recentScreenshot = if (config.enableRecentScreenshot) {
                            state.recentScreenshot
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    private fun updateClipboardListener(enabled: Boolean) {
        val manager = clipboardManager ?: return
        if (enabled && !isClipboardListenerRegistered) {
            runCatching {
                manager.addPrimaryClipChangedListener(primaryClipListener)
                isClipboardListenerRegistered = true
                captureClipboardClip()
            }
        } else if (!enabled && isClipboardListenerRegistered) {
            runCatching {
                manager.removePrimaryClipChangedListener(primaryClipListener)
            }
            isClipboardListenerRegistered = false
        }
    }

    private fun captureClipboardClip() {
        if (!themePreferences.config.value.enableClipboard) return
        val manager = clipboardManager ?: return
        val clip = runCatching { manager.primaryClip }.getOrNull() ?: return
        if (clip.itemCount <= 0) return

        // Respect Android 13+ sensitive clipboard flags (e.g., passwords / OTPs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isSensitive = clip.description.extras?.getBoolean(
                ClipDescription.EXTRA_IS_SENSITIVE,
                false
            ) == true
            if (isSensitive) return
        }

        val text = runCatching {
            clip.getItemAt(0).coerceToText(this)?.toString()?.trim()
        }.getOrNull().orEmpty()
        if (text.isEmpty()) return

        serviceScope.launch(Dispatchers.IO) {
            clipboardDao.upsertClip(text, System.currentTimeMillis())
        }
    }

    private fun refreshCameraPermission() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        _uiState.update { it.copy(hasCameraPermission = granted) }
    }

    private fun switchMode(targetMode: KeyboardMode, toggleToTyping: Boolean = true) {
        _uiState.update { state ->
            val nextMode = if (toggleToTyping && state.mode == targetMode) {
                KeyboardMode.TYPING
            } else {
                targetMode
            }
            state.copy(
                mode = nextMode,
                flashlightEnabled = if (nextMode != KeyboardMode.SCANNER) false else state.flashlightEnabled,
                pendingManualCode = null
            )
        }
        actionHandler.triggerKeyFeedback()
    }

    private fun toggleScannerMode() {
        refreshCameraPermission()
        val defaultManual = themePreferences.config.value.defaultManualScan
        _uiState.update { state ->
            val nextMode = if (state.mode == KeyboardMode.SCANNER) {
                KeyboardMode.TYPING
            } else {
                KeyboardMode.SCANNER
            }
            state.copy(
                mode = nextMode,
                flashlightEnabled = if (nextMode != KeyboardMode.SCANNER) false else state.flashlightEnabled,
                isManualScanMode = if (nextMode == KeyboardMode.SCANNER) defaultManual else state.isManualScanMode,
                pendingManualCode = null
            )
        }
        actionHandler.triggerKeyFeedback()
    }

    private fun toggleManualScanMode() {
        _uiState.update { state ->
            state.copy(
                isManualScanMode = !state.isManualScanMode,
                pendingManualCode = null
            )
        }
        actionHandler.triggerKeyFeedback()
    }

    private fun toggleHistoryMode() = switchMode(KeyboardMode.HISTORY)

    private fun toggleEmojiMode() = switchMode(KeyboardMode.EMOJI)

    private fun toggleClipboardMode() = switchMode(KeyboardMode.CLIPBOARD)

    private fun toggleQrGeneratorMode() {
        if (_uiState.value.mode == KeyboardMode.QR_GENERATOR) {
            switchMode(KeyboardMode.TYPING, toggleToTyping = false)
            return
        }
        val state = _uiState.value
        val sourceText = actionHandler.getSelectedText()?.takeIf { it.isNotBlank() }
            ?: actionHandler.getTextBeforeCursor(500)?.takeIf { it.isNotBlank() }
            ?: state.clipboardItems.firstOrNull()?.content
            ?: state.scanHistory.firstOrNull()?.content

        _uiState.update {
            it.copy(
                mode = KeyboardMode.QR_GENERATOR,
                reverseQrText = sourceText,
                flashlightEnabled = false,
                pendingManualCode = null
            )
        }
        actionHandler.triggerKeyFeedback()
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
        actionHandler.triggerKeyFeedback()
    }

    private fun openNumpadMode() {
        _uiState.update {
            it.copy(
                mode = KeyboardMode.NUMPAD,
                flashlightEnabled = false
            )
        }
        actionHandler.triggerKeyFeedback()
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
        actionHandler.triggerKeyFeedback()
    }

    private fun toggleHistoryStrip() {
        val current = themePreferences.config.value.showHistoryStrip
        themePreferences.setShowHistoryStrip(!current)
        actionHandler.triggerKeyFeedback()
    }

    private fun updateAutoCapitalize() {
        if (!themePreferences.config.value.autoCapitalizeSentences) {
            if (_uiState.value.shiftState == ShiftState.ON) {
                _uiState.update { it.copy(shiftState = ShiftState.OFF) }
            }
            return
        }
        if (_uiState.value.shiftState == ShiftState.CAPS_LOCK) return
        val nextShift = if (actionHandler.shouldAutoCapitalizeSentence()) {
            ShiftState.ON
        } else {
            ShiftState.OFF
        }
        _uiState.update { state ->
            if (state.shiftState == ShiftState.CAPS_LOCK || state.shiftState == nextShift) {
                state
            } else {
                state.copy(shiftState = nextShift)
            }
        }
    }

    private fun refreshHasInputText() {
        val ic = currentInputConnection
        val hasText = if (ic == null) {
            false
        } else {
            val before = ic.getTextBeforeCursor(16, 0)?.toString().orEmpty()
            val selected = ic.getSelectedText(0)?.toString().orEmpty()
            val after = ic.getTextAfterCursor(16, 0)?.toString().orEmpty()
            (before + selected + after).isNotBlank()
        }
        _uiState.update { state ->
            if (state.hasInputText == hasText) state else state.copy(hasInputText = hasText)
        }
    }

    private fun refreshSuggestions() {
        if (!themePreferences.config.value.enableWordSuggestions) {
            clearSuggestions()
            return
        }
        val currentWord = actionHandler.getCurrentWordBeforeCursor()
        val suggestions = if (currentWord.isNotEmpty()) {
            offlineDictionary.getSuggestions(currentWord, limit = 5)
        } else {
            emptyList()
        }
        _uiState.update { it.copy(currentSuggestions = suggestions) }
    }

    private fun clearSuggestions() {
        _uiState.update {
            if (it.currentSuggestions.isEmpty()) it else it.copy(currentSuggestions = emptyList())
        }
    }

    private fun learnCurrentWordBeforeDelimiter() {
        val currentWord = actionHandler.getCurrentWordBeforeCursor()
        if (currentWord.length >= 3) {
            offlineDictionary.learnWord(currentWord, learnedWordDao, serviceScope)
        }
    }

    private inline fun commitDelimiterAction(crossinline action: () -> Unit) {
        learnCurrentWordBeforeDelimiter()
        action()
        clearSuggestions()
        updateAutoCapitalize()
        refreshHasInputText()
    }

    private fun onBackspacePressed() {
        actionHandler.deleteBackward()
        refreshSuggestions()
        updateAutoCapitalize()
        refreshHasInputText()
    }

    private fun onSuggestionSelected(suggestion: String) {
        actionHandler.commitSuggestion(suggestion)
        offlineDictionary.learnWord(suggestion, learnedWordDao, serviceScope)
        _uiState.update { state ->
            state.copy(
                shiftState = if (state.shiftState == ShiftState.ON) ShiftState.OFF else state.shiftState,
                currentSuggestions = emptyList()
            )
        }
        updateAutoCapitalize()
        refreshHasInputText()
    }

    private fun onCharacterTyped(char: String) {
        val isLetter = char.length == 1 && char[0].isLetter()
        if (!isLetter) {
            commitDelimiterAction { actionHandler.commitText(char) }
            return
        }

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
        refreshSuggestions()
        refreshHasInputText()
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

    private fun toggleAiRewriteMode() {
        if (_uiState.value.mode == KeyboardMode.AI_REWRITE) {
            aiRewriteJob?.cancel()
            aiRewriteJob = null
            _uiState.update {
                it.copy(
                    mode = KeyboardMode.TYPING,
                    aiIsLoading = false
                )
            }
            actionHandler.triggerKeyFeedback()
            return
        }

        val snapshot = actionHandler.captureAiTargetText()
        _uiState.update {
            it.copy(
                mode = KeyboardMode.AI_REWRITE,
                flashlightEnabled = false,
                pendingManualCode = null,
                aiTargetSnapshot = snapshot,
                aiSelectedTone = null,
                aiRewrittenText = null,
                aiIsLoading = false,
                aiErrorMessage = null
            )
        }
        actionHandler.triggerKeyFeedback()
    }

    private fun runAiRewrite(tone: AiTone) {
        val snapshot = _uiState.value.aiTargetSnapshot ?: return
        val config = themePreferences.config.value

        aiRewriteJob?.cancel()
        _uiState.update {
            it.copy(
                aiSelectedTone = tone,
                aiIsLoading = true,
                aiErrorMessage = null
            )
        }
        actionHandler.triggerKeyFeedback()

        aiRewriteJob = serviceScope.launch {
            val result = AiRewriteClient.rewriteText(
                text = snapshot.text,
                tone = tone,
                config = AiConfig(
                    provider = config.aiProvider,
                    apiKey = config.aiApiKey,
                    model = config.aiModel
                )
            )
            result.onSuccess { rewritten ->
                _uiState.update {
                    it.copy(
                        aiIsLoading = false,
                        aiRewrittenText = rewritten,
                        aiErrorMessage = null
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        aiIsLoading = false,
                        aiErrorMessage = error.message ?: "Unable to rewrite text."
                    )
                }
            }
        }
    }

    private fun applyAiReplacement() {
        val state = _uiState.value
        val snapshot = state.aiTargetSnapshot ?: return
        val rewritten = state.aiRewrittenText?.takeIf { it.isNotBlank() } ?: return

        suppressNextSelectionSuggestions = true
        actionHandler.replaceAiTargetText(snapshot, rewritten)
        aiRewriteJob?.cancel()
        aiRewriteJob = null
        _uiState.update {
            it.copy(
                mode = KeyboardMode.TYPING,
                aiTargetSnapshot = null,
                aiSelectedTone = null,
                aiRewrittenText = null,
                aiIsLoading = false,
                aiErrorMessage = null
            )
        }
        clearSuggestions()
        updateAutoCapitalize()
        refreshHasInputText()
    }

    private fun refreshRecentScreenshot(editorInfo: EditorInfo? = currentInputEditorInfo) {
        screenshotCheckJob?.cancel()
        val config = themePreferences.config.value
        if (!config.enableRecentScreenshot ||
            !RecentScreenshotHelper.acceptsImages(editorInfo) ||
            !RecentScreenshotHelper.hasMediaPermission(this)
        ) {
            _uiState.update { it.copy(recentScreenshot = null) }
            return
        }

        screenshotCheckJob = serviceScope.launch {
            val recent = RecentScreenshotHelper.findRecentScreenshot(
                context = this@ScanKeysImeService,
                lastHandledId = themePreferences.getLastHandledScreenshotId()
            )
            _uiState.update { it.copy(recentScreenshot = recent) }
        }
    }

    private fun pasteRecentScreenshot(screenshot: RecentScreenshot) {
        themePreferences.setLastHandledScreenshotId(screenshot.id)
        _uiState.update { it.copy(recentScreenshot = null) }
        actionHandler.triggerKeyFeedback()

        serviceScope.launch {
            RecentScreenshotHelper.commitScreenshot(
                context = this@ScanKeysImeService,
                inputConnection = currentInputConnection,
                editorInfo = currentInputEditorInfo,
                screenshotUri = screenshot.contentUri
            )
        }
    }

    private fun dismissRecentScreenshot(screenshot: RecentScreenshot) {
        themePreferences.setLastHandledScreenshotId(screenshot.id)
        _uiState.update { it.copy(recentScreenshot = null) }
        actionHandler.triggerKeyFeedback()
    }

    private fun onEmojiSelected(emoji: String) {
        suppressNextSelectionSuggestions = true
        actionHandler.commitText(emoji)
        clearSuggestions()
        val updatedRecents = themePreferences.recordEmojiUsed(emoji)
        _uiState.update { it.copy(recentEmojis = updatedRecents) }
        refreshHasInputText()
    }

    private fun commitScannedCode(rawValue: String, formatLabel: String) {
        if (rawValue.isBlank()) return
        val state = _uiState.value
        val config = themePreferences.config.value

        actionHandler.triggerScanSuccessFeedback()

        val parsedChips = if (config.enableSmartQrParser) {
            SmartQrParser.parse(rawValue)
        } else {
            emptyList()
        }

        if (parsedChips.isNotEmpty()) {
            // Surface extracted UPI/Wi-Fi chips in Row 2 instead of committing the raw payload
            clearSuggestions()
            _uiState.update {
                it.copy(
                    mode = KeyboardMode.TYPING,
                    flashlightEnabled = false,
                    pendingManualCode = null,
                    smartQrChips = parsedChips
                )
            }
        } else {
            suppressNextSelectionSuggestions = true
            actionHandler.commitText(rawValue, feedback = false)
            clearSuggestions()

            if (state.autoEnterEnabled) {
                actionHandler.applyScanSuffix(config.scanSuffix)
                _uiState.update {
                    it.copy(
                        pendingManualCode = null,
                        smartQrChips = emptyList()
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        mode = KeyboardMode.TYPING,
                        flashlightEnabled = false,
                        pendingManualCode = null,
                        smartQrChips = emptyList()
                    )
                }
            }
            updateAutoCapitalize()
            refreshHasInputText()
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
    private fun ScanKeysImeContent(
        state: KeyboardUiState,
        themeConfig: SBoardThemeConfig
    ) {
        val colors = SBoardTheme.colors
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomChinHeight = maxOf(navBarBottom, 36.dp)
        val previewScope = rememberCoroutineScope()
        var rootWidthPx by remember { mutableIntStateOf(0) }
        var activeKeyPreview by remember { mutableStateOf<KeyPreviewState?>(null) }
        var dismissPreviewJob by remember { mutableStateOf<Job?>(null) }

        LaunchedEffect(state.mode, themeConfig.enableKeyPreviewPopup) {
            if (!themeConfig.enableKeyPreviewPopup ||
                (state.mode != KeyboardMode.TYPING && state.mode != KeyboardMode.SYMBOLS)
            ) {
                dismissPreviewJob?.cancel()
                dismissPreviewJob = null
                activeKeyPreview = null
            }
        }

        val handleKeyPreviewChange: (KeyPreviewState?) -> Unit = { preview ->
            if (!themeConfig.enableKeyPreviewPopup) {
                dismissPreviewJob?.cancel()
                dismissPreviewJob = null
                activeKeyPreview = null
            } else if (preview != null) {
                dismissPreviewJob?.cancel()
                dismissPreviewJob = null
                activeKeyPreview = preview
            } else {
                dismissPreviewJob?.cancel()
                dismissPreviewJob = previewScope.launch {
                    delay(45L)
                    activeKeyPreview = null
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { rootWidthPx = it.width }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
            ) {
            TopUtilityBar(
                isScannerActive = state.mode == KeyboardMode.SCANNER,
                isHistoryActive = state.mode == KeyboardMode.HISTORY,
                isEmojiActive = state.mode == KeyboardMode.EMOJI,
                isClipboardActive = state.mode == KeyboardMode.CLIPBOARD,
                isQrGeneratorActive = state.mode == KeyboardMode.QR_GENERATOR,
                isAiActive = state.mode == KeyboardMode.AI_REWRITE,
                showHistoryStrip = themeConfig.showHistoryStrip,
                enableWordSuggestions = themeConfig.enableWordSuggestions,
                enableEmojiPicker = themeConfig.enableEmojiPicker,
                enableSmartQrParser = themeConfig.enableSmartQrParser,
                enableClipboard = themeConfig.enableClipboard,
                enableReverseQr = themeConfig.enableReverseQr,
                enableAiAssistant = themeConfig.enableAiAssistant,
                enableRecentScreenshot = themeConfig.enableRecentScreenshot,
                hasInputText = state.hasInputText,
                isManualScanMode = state.isManualScanMode,
                autoEnterEnabled = state.autoEnterEnabled,
                scanSuffix = themeConfig.scanSuffix,
                flashlightEnabled = state.flashlightEnabled,
                currentSuggestions = state.currentSuggestions,
                smartQrChips = state.smartQrChips,
                recentScreenshot = state.recentScreenshot,
                recentScans = state.scanHistory.take(10),
                recentEmojis = state.recentEmojis,
                onScanClick = ::toggleScannerMode,
                onToggleHistoryStrip = ::toggleHistoryStrip,
                onToggleManualScanMode = ::toggleManualScanMode,
                onToggleAutoEnter = {
                    _uiState.update { it.copy(autoEnterEnabled = !it.autoEnterEnabled) }
                    actionHandler.triggerKeyFeedback()
                },
                onToggleFlashlight = {
                    _uiState.update { it.copy(flashlightEnabled = !it.flashlightEnabled) }
                    actionHandler.triggerKeyFeedback()
                },
                onEmojiClick = ::toggleEmojiMode,
                onClipboardClick = ::toggleClipboardMode,
                onReverseQrClick = ::toggleQrGeneratorMode,
                onAiClick = ::toggleAiRewriteMode,
                onSuggestionClick = ::onSuggestionSelected,
                onScreenshotClick = ::pasteRecentScreenshot,
                onDismissScreenshot = ::dismissRecentScreenshot,
                onSmartQrChipClick = { chip ->
                    suppressNextSelectionSuggestions = true
                    actionHandler.commitText(chip.value)
                    clearSuggestions()
                    refreshHasInputText()
                },
                onDismissSmartQr = {
                    _uiState.update { it.copy(smartQrChips = emptyList()) }
                },
                onRecentChipClick = { text ->
                    actionHandler.commitText(text)
                    clearSuggestions()
                    refreshHasInputText()
                },
                onQuickEmojiClick = ::onEmojiSelected,
                onHistoryClick = ::toggleHistoryMode,
                onSettingsClick = {
                    actionHandler.openSettings()
                }
            )

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                when (state.mode) {
                    KeyboardMode.TYPING -> {
                        QwertyKeyboard(
                            shiftState = state.shiftState,
                            onCharacterClick = ::onCharacterTyped,
                            onDigitLongPress = { digit ->
                                commitDelimiterAction { actionHandler.commitText(digit) }
                            },
                            onShiftClick = ::onShiftTapped,
                            onBackspaceClick = ::onBackspacePressed,
                            onSymbolsClick = ::toggleSymbolsMode,
                            onGlobeClick = { actionHandler.switchToNextIme() },
                            onSpaceClick = { commitDelimiterAction { actionHandler.handleSpaceTap() } },
                            onCursorDrag = { steps ->
                                actionHandler.moveCursor(steps)
                                refreshSuggestions()
                            },
                            onEnterClick = { commitDelimiterAction { actionHandler.performEnter() } },
                            onKeyPreviewChange = handleKeyPreviewChange
                        )
                    }

                    KeyboardMode.SYMBOLS -> {
                        SymbolsKeyboard(
                            symbolPage = state.symbolPage,
                            onSymbolClick = { symbol ->
                                commitDelimiterAction { actionHandler.commitText(symbol) }
                            },
                            onTogglePage = {
                                _uiState.update { current ->
                                    val nextPage = if (current.symbolPage == SymbolPage.PRIMARY) {
                                        SymbolPage.SECONDARY
                                    } else {
                                        SymbolPage.PRIMARY
                                    }
                                    current.copy(symbolPage = nextPage)
                                }
                                actionHandler.triggerKeyFeedback()
                            },
                            onBackspaceClick = ::onBackspacePressed,
                            onAbcClick = ::toggleSymbolsMode,
                            onNumpadClick = ::openNumpadMode,
                            onSpaceClick = { commitDelimiterAction { actionHandler.handleSpaceTap() } },
                            onCursorDrag = { steps ->
                                actionHandler.moveCursor(steps)
                                refreshSuggestions()
                            },
                            onEnterClick = { commitDelimiterAction { actionHandler.performEnter() } },
                            onKeyPreviewChange = handleKeyPreviewChange
                        )
                    }

                    KeyboardMode.NUMPAD -> {
                        NumpadKeyboard(
                            onKeyClick = { key ->
                                commitDelimiterAction { actionHandler.commitText(key) }
                            },
                            onAbcClick = {
                                _uiState.update { it.copy(mode = KeyboardMode.TYPING) }
                                actionHandler.triggerKeyFeedback()
                            },
                            onSymbolsClick = {
                                _uiState.update {
                                    it.copy(
                                        mode = KeyboardMode.SYMBOLS,
                                        symbolPage = SymbolPage.PRIMARY
                                    )
                                }
                                actionHandler.triggerKeyFeedback()
                            },
                            onBackspaceClick = ::onBackspacePressed,
                            onSpaceClick = { commitDelimiterAction { actionHandler.handleSpaceTap() } },
                            onEnterClick = { commitDelimiterAction { actionHandler.performEnter() } }
                        )
                    }

                    KeyboardMode.EMOJI -> {
                        EmojiPanel(
                            recentEmojis = state.recentEmojis,
                            onEmojiClick = ::onEmojiSelected,
                            onCategoryClick = { actionHandler.triggerKeyFeedback() },
                            onAbcClick = {
                                _uiState.update { it.copy(mode = KeyboardMode.TYPING) }
                                actionHandler.triggerKeyFeedback()
                            },
                            onSpaceClick = {
                                actionHandler.commitText(
                                    text = " ",
                                    keyType = KeyFeedbackType.SPACE
                                )
                                refreshHasInputText()
                            },
                            onBackspaceClick = {
                                actionHandler.deleteBackward()
                                refreshHasInputText()
                            }
                        )
                    }

                    KeyboardMode.CLIPBOARD -> {
                        ClipboardPanel(
                            items = state.clipboardItems,
                            onPasteItem = { item ->
                                suppressNextSelectionSuggestions = true
                                actionHandler.commitText(item.content)
                                clearSuggestions()
                                refreshHasInputText()
                            },
                            onTogglePin = { item ->
                                serviceScope.launch(Dispatchers.IO) {
                                    clipboardDao.setPinned(item.id, !item.isPinned)
                                }
                                actionHandler.triggerKeyFeedback()
                            },
                            onDeleteItem = { item ->
                                serviceScope.launch(Dispatchers.IO) {
                                    clipboardDao.deleteById(item.id)
                                }
                            },
                            onClearUnpinned = {
                                serviceScope.launch(Dispatchers.IO) {
                                    clipboardDao.clearUnpinned()
                                }
                            },
                            onClose = {
                                _uiState.update { it.copy(mode = KeyboardMode.TYPING) }
                                actionHandler.triggerKeyFeedback()
                            }
                        )
                    }

                    KeyboardMode.QR_GENERATOR -> {
                        QrGeneratorPanel(
                            sourceText = state.reverseQrText,
                            onClose = {
                                _uiState.update { it.copy(mode = KeyboardMode.TYPING) }
                                actionHandler.triggerKeyFeedback()
                            }
                        )
                    }

                    KeyboardMode.AI_REWRITE -> {
                        AiRewritePanel(
                            hasApiKey = themeConfig.aiApiKey.isNotBlank(),
                            originalText = state.aiTargetSnapshot?.text,
                            selectedTone = state.aiSelectedTone,
                            rewrittenText = state.aiRewrittenText,
                            isLoading = state.aiIsLoading,
                            errorMessage = state.aiErrorMessage,
                            onSelectTone = ::runAiRewrite,
                            onRetry = {
                                state.aiSelectedTone?.let(::runAiRewrite)
                            },
                            onReplace = ::applyAiReplacement,
                            onOpenSettings = {
                                actionHandler.openSettings()
                            },
                            onClose = {
                                aiRewriteJob?.cancel()
                                aiRewriteJob = null
                                _uiState.update {
                                    it.copy(
                                        mode = KeyboardMode.TYPING,
                                        aiIsLoading = false
                                    )
                                }
                                actionHandler.triggerKeyFeedback()
                            }
                        )
                    }

                    KeyboardMode.SCANNER -> {
                        InlineScannerPanel(
                            lifecycleOwner = this@ScanKeysImeService,
                            hasCameraPermission = state.hasCameraPermission,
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
                                actionHandler.triggerKeyFeedback()
                            },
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
                                refreshHasInputText()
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
                                actionHandler.triggerKeyFeedback()
                            }
                        )
                    }
                }
            }

            // Dedicated chin strip so the system dismiss chevron (v) never overlaps keys or scanner controls
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bottomChinHeight)
            )
            }

            val preview = activeKeyPreview
            if (themeConfig.enableKeyPreviewPopup && preview != null && rootWidthPx > 0) {
                KeyPreviewBubbleOverlay(
                    preview = preview,
                    containerWidthPx = rootWidthPx,
                    modifier = Modifier.zIndex(20f)
                )
            }
        }
    }

    @Composable
    private fun KeyPreviewBubbleOverlay(
        preview: KeyPreviewState,
        containerWidthPx: Int,
        modifier: Modifier = Modifier
    ) {
        val colors = SBoardTheme.colors
        val density = LocalDensity.current
        val bubbleWidth = 52.dp
        val bubbleHeight = 56.dp
        val bubbleShape = RoundedCornerShape(12.dp)

        val bubbleWidthPx = with(density) { bubbleWidth.toPx() }
        val bubbleHeightPx = with(density) { bubbleHeight.toPx() }
        val verticalGapPx = with(density) { 6.dp.toPx() }
        val horizontalMarginPx = with(density) { 4.dp.toPx() }

        val maxX = (containerWidthPx - bubbleWidthPx - horizontalMarginPx)
            .coerceAtLeast(horizontalMarginPx)
        val clampedX = (preview.anchorX + (preview.keyWidth - bubbleWidthPx) / 2f)
            .coerceIn(horizontalMarginPx, maxX)
            .roundToInt()
        val clampedY = (preview.anchorY - bubbleHeightPx - verticalGapPx)
            .coerceAtLeast(0f)
            .roundToInt()

        val bubbleBackground = if (colors.isLight) colors.keySurface else colors.keyPressed

        Surface(
            shape = bubbleShape,
            color = bubbleBackground,
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
            modifier = modifier
                .offset { IntOffset(clampedX, clampedY) }
                .size(width = bubbleWidth, height = bubbleHeight)
                .shadow(6.dp, bubbleShape)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = preview.label,
                    color = colors.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
