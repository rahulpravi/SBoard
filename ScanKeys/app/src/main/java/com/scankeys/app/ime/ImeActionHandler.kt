package com.scankeys.app.ime

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import com.scankeys.app.MainActivity
import com.scankeys.app.ui.theme.SBoardThemeConfig
import com.scankeys.app.ui.theme.ScanSuffix
import kotlinx.coroutines.flow.StateFlow

/**
 * Semantic key category mapped to Android keyboard sound effects.
 */
enum class KeyFeedbackType(val soundEffect: Int) {
    STANDARD(AudioManager.FX_KEYPRESS_STANDARD),
    SPACE(AudioManager.FX_KEYPRESS_SPACEBAR),
    DELETE(AudioManager.FX_KEYPRESS_DELETE),
    ENTER(AudioManager.FX_KEYPRESS_RETURN)
}

/**
 * Encapsulates all InputConnection text editing, cursor movement,
 * IME switching, scan suffix handling, and audio/haptic feedback actions.
 * Reads [settingsFlow] live on every keypress and scan so Setting changes apply immediately.
 */
class ImeActionHandler(
    private val service: InputMethodService,
    private val settingsFlow: StateFlow<SBoardThemeConfig>
) {
    var inputView: View? = null

    private var lastSpaceTapElapsedMs: Long = 0L

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            service.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            service.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val audioManager: AudioManager? by lazy {
        service.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private var toneGenerator: ToneGenerator? = null

    /**
     * Commits text into the currently focused editor and plays optional keypress feedback.
     */
    fun commitText(
        text: String,
        feedback: Boolean = true,
        keyType: KeyFeedbackType = KeyFeedbackType.STANDARD
    ) {
        lastSpaceTapElapsedMs = 0L
        val ic = service.currentInputConnection ?: return
        ic.commitText(text, 1)
        if (feedback) {
            triggerKeyFeedback(keyType)
        }
    }

    /**
     * Handles Spacebar tap, converting a double-tap within 450ms after a letter or digit
     * into ". " when enableDoubleSpacePeriod is active.
     */
    fun handleSpaceTap() {
        val ic = service.currentInputConnection ?: return
        val now = SystemClock.elapsedRealtime()
        val isDoubleTap = settingsFlow.value.enableDoubleSpacePeriod &&
            (now - lastSpaceTapElapsedMs) <= DOUBLE_SPACE_WINDOW_MS

        if (isDoubleTap) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                lastSpaceTapElapsedMs = 0L
                triggerKeyFeedback(KeyFeedbackType.SPACE)
                return
            }
        }

        ic.commitText(" ", 1)
        lastSpaceTapElapsedMs = now
        triggerKeyFeedback(KeyFeedbackType.SPACE)
    }

    /**
     * Appends the configured batch scan suffix after committing a scanned barcode/QR.
     */
    fun applyScanSuffix(suffix: ScanSuffix) {
        val ic = service.currentInputConnection ?: return
        when (suffix) {
            ScanSuffix.NONE -> Unit
            ScanSuffix.ENTER -> performEnter(feedback = false)
            ScanSuffix.TAB -> {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_TAB))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_TAB))
            }
            ScanSuffix.SPACE -> ic.commitText(" ", 1)
            ScanSuffix.COMMA -> ic.commitText(", ", 1)
        }
    }

    /**
     * Returns the currently selected text in the active editor, if any.
     */
    fun getSelectedText(): String? {
        return service.currentInputConnection?.getSelectedText(0)?.toString()
    }

    /**
     * Returns up to [maxChars] characters immediately preceding the cursor.
     */
    fun getTextBeforeCursor(maxChars: Int = 500): String? {
        return service.currentInputConnection?.getTextBeforeCursor(maxChars, 0)?.toString()
    }

    /**
     * Captures selected text (preferred) or surrounding text around the cursor for AI rewriting.
     */
    fun captureAiTargetText(): AiTargetSnapshot? {
        val ic = service.currentInputConnection ?: return null
        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            return AiTargetSnapshot(
                text = selected,
                isSelection = true,
                beforeLength = 0,
                afterLength = 0
            )
        }
        val before = ic.getTextBeforeCursor(500, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(500, 0)?.toString().orEmpty()
        val combined = before + after
        if (combined.isBlank()) return null
        return AiTargetSnapshot(
            text = combined,
            isSelection = false,
            beforeLength = before.length,
            afterLength = after.length
        )
    }

    /**
     * Atomically replaces either the selected text or captured field text with the AI result.
     */
    fun replaceAiTargetText(snapshot: AiTargetSnapshot, replacement: String) {
        lastSpaceTapElapsedMs = 0L
        val ic = service.currentInputConnection ?: return
        ic.beginBatchEdit()
        try {
            if (snapshot.isSelection) {
                val activeSelected = ic.getSelectedText(0)?.toString()
                if (!activeSelected.isNullOrEmpty()) {
                    ic.commitText(replacement, 1)
                } else {
                    ic.deleteSurroundingText(snapshot.text.length, 0)
                    ic.commitText(replacement, 1)
                }
            } else {
                ic.deleteSurroundingText(snapshot.beforeLength, snapshot.afterLength)
                ic.commitText(replacement, 1)
            }
        } finally {
            ic.endBatchEdit()
        }
        triggerKeyFeedback(KeyFeedbackType.STANDARD)
    }

    /**
     * Returns the trailing alphabetic word immediately before the cursor.
     */
    fun getCurrentWordBeforeCursor(): String {
        val ic = service.currentInputConnection ?: return ""
        val textBefore = ic.getTextBeforeCursor(32, 0)?.toString() ?: return ""
        return textBefore.takeLastWhile { it.isLetter() }
    }

    /**
     * Checks whether sentence auto-capitalization should activate Shift at the current cursor.
     */
    fun shouldAutoCapitalizeSentence(): Boolean {
        val ic = service.currentInputConnection ?: return false
        val editorInfo = service.currentInputEditorInfo ?: return false
        val inputType = editorInfo.inputType
        val typeClass = inputType and InputType.TYPE_MASK_CLASS
        if (typeClass != InputType.TYPE_CLASS_TEXT) return false

        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_URI
        ) {
            return false
        }

        val capsMode = ic.getCursorCapsMode(inputType or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
        return capsMode != 0
    }

    /**
     * Replaces the partial word before the cursor with the selected suggestion and a trailing space.
     */
    fun commitSuggestion(suggestion: String) {
        lastSpaceTapElapsedMs = 0L
        val ic = service.currentInputConnection ?: return
        val currentWord = getCurrentWordBeforeCursor()
        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        ic.commitText("$suggestion ", 1)
        triggerKeyFeedback(KeyFeedbackType.STANDARD)
    }

    /**
     * Deletes the active selection or one character before the cursor.
     */
    fun deleteBackward(feedback: Boolean = true) {
        lastSpaceTapElapsedMs = 0L
        val ic = service.currentInputConnection ?: return
        val selectedText = ic.getSelectedText(0)
        if (!selectedText.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        if (feedback) {
            triggerKeyFeedback(KeyFeedbackType.DELETE)
        }
    }

    /**
     * Dispatches either a newline or the editor's IME action (Search, Send, Done, etc.).
     */
    fun performEnter(feedback: Boolean = true) {
        lastSpaceTapElapsedMs = 0L
        val ic = service.currentInputConnection ?: return
        val editorInfo = service.currentInputEditorInfo

        if (editorInfo == null) {
            ic.commitText("\n", 1)
        } else {
            val imeAction = editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
            val noEnterAction = (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
            val isMultiLine = (editorInfo.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

            if (!noEnterAction && !isMultiLine && imeAction != EditorInfo.IME_ACTION_NONE &&
                imeAction != EditorInfo.IME_ACTION_UNSPECIFIED
            ) {
                ic.performEditorAction(imeAction)
            } else {
                ic.commitText("\n", 1)
            }
        }

        if (feedback) {
            triggerKeyFeedback(KeyFeedbackType.ENTER)
        }
    }

    /**
     * Moves the text cursor left (negative steps) or right (positive steps)
     * in response to horizontal spacebar drag gestures.
     */
    fun moveCursor(steps: Int) {
        if (steps == 0) return
        lastSpaceTapElapsedMs = 0L
        val ic = service.currentInputConnection ?: return
        val keyCode = if (steps < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        val count = kotlin.math.abs(steps)

        repeat(count) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
        if (settingsFlow.value.vibrateOnKeypress) {
            vibrateKeypress()
        }
    }

    /**
     * Switches to the next enabled system Input Method.
     */
    fun switchToNextIme() {
        triggerKeyFeedback(KeyFeedbackType.STANDARD)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val switched = service.switchToNextInputMethod(false)
            if (switched) return
        }
        val imm = service.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val token = service.window?.window?.attributes?.token
        if (imm != null && token != null) {
            @Suppress("DEPRECATION")
            imm.switchToNextInputMethod(token, false)
        } else {
            imm?.showInputMethodPicker()
        }
    }

    /**
     * Opens the ScanKeys onboarding/settings activity directly on the Settings tab.
     */
    fun openSettings() {
        val intent = Intent(service, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
        }
        service.startActivity(intent)
    }

    /**
     * Triggers keypress vibration and/or explicit-volume system keypress sound live from settings.
     */
    fun triggerKeyFeedback(keyType: KeyFeedbackType = KeyFeedbackType.STANDARD) {
        val settings = settingsFlow.value
        if (settings.vibrateOnKeypress) {
            vibrateKeypress()
        }
        if (settings.soundOnKeypress) {
            runCatching {
                audioManager?.playSoundEffect(keyType.soundEffect, KEYPRESS_SOUND_VOLUME)
            }
        }
    }

    /**
     * Triggers scan success beep (STREAM_MUSIC) and/or strong scan vibration live from settings.
     */
    fun triggerScanSuccessFeedback() {
        val settings = settingsFlow.value
        if (settings.beepOnScan) {
            playScanBeep()
        }
        if (settings.vibrateOnScan) {
            vibrateScanPulse()
        }
    }

    fun release() {
        inputView = null
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    private fun playScanBeep() {
        try {
            val generator = toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 80).also {
                toneGenerator = it
            }
            if (!generator.startTone(ToneGenerator.TONE_PROP_BEEP, 120)) {
                runCatching { generator.release() }
                toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 80).also { recreated ->
                    recreated.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
                }
            }
        } catch (_: Throwable) {
            runCatching { toneGenerator?.release() }
            toneGenerator = null
        }
    }

    private fun vibrateKeypress() {
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !vib.hasAmplitudeControl()) {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                } else {
                    vib.vibrate(VibrationEffect.createOneShot(20L, 140))
                }
            }
        } else {
            @Suppress("DEPRECATION")
            inputView?.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            )
        }
    }

    private fun vibrateScanPulse() {
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(VibrationEffect.createOneShot(50L, 220))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(50L)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            inputView?.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            )
        }
    }

    private companion object {
        const val DOUBLE_SPACE_WINDOW_MS = 450L
        const val KEYPRESS_SOUND_VOLUME = 0.7f
    }
}
