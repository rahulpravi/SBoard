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
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import com.scankeys.app.MainActivity
import com.scankeys.app.ui.theme.ScanSuffix

/**
 * Encapsulates all InputConnection text editing, cursor movement,
 * IME switching, scan suffix handling, and audio/haptic feedback actions.
 */
class ImeActionHandler(
    private val service: InputMethodService
) {
    @Volatile
    var vibrateOnKeypress: Boolean = true

    @Volatile
    var soundOnKeypress: Boolean = false

    @Volatile
    var beepOnScan: Boolean = true

    @Volatile
    var vibrateOnScan: Boolean = true

    @Volatile
    var enableDoubleSpacePeriod: Boolean = true

    private var lastSpaceTapElapsedMs: Long = 0L

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = service.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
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
        soundEffect: Int = AudioManager.FX_KEYPRESS_STANDARD
    ) {
        lastSpaceTapElapsedMs = 0L
        val ic = service.currentInputConnection ?: return
        ic.commitText(text, 1)
        if (feedback) {
            triggerKeyFeedback(soundEffect)
        }
    }

    /**
     * Handles Spacebar tap, converting a double-tap within 450ms after a letter or digit
     * into ". " when enableDoubleSpacePeriod is active.
     */
    fun handleSpaceTap() {
        val ic = service.currentInputConnection ?: return
        val now = SystemClock.elapsedRealtime()
        val isDoubleTap = enableDoubleSpacePeriod && (now - lastSpaceTapElapsedMs) <= DOUBLE_SPACE_WINDOW_MS

        if (isDoubleTap) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                lastSpaceTapElapsedMs = 0L
                triggerKeyFeedback(AudioManager.FX_KEYPRESS_SPACEBAR)
                return
            }
        }

        ic.commitText(" ", 1)
        lastSpaceTapElapsedMs = now
        triggerKeyFeedback(AudioManager.FX_KEYPRESS_SPACEBAR)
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
        triggerKeyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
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
        triggerKeyFeedback(AudioManager.FX_KEYPRESS_STANDARD)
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
            triggerKeyFeedback(AudioManager.FX_KEYPRESS_DELETE)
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
            triggerKeyFeedback(AudioManager.FX_KEYPRESS_RETURN)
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
        vibrateKeypress()
    }

    /**
     * Switches to the next enabled system Input Method.
     */
    fun switchToNextIme() {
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
     * Triggers keypress vibration and/or system keypress audio effect based on user settings.
     */
    fun triggerKeyFeedback(soundEffect: Int = AudioManager.FX_KEYPRESS_STANDARD) {
        vibrateKeypress()
        if (soundOnKeypress) {
            runCatching {
                audioManager?.playSoundEffect(soundEffect)
            }
        }
    }

    /**
     * Triggers scan success beep and/or scan vibration based on user settings.
     */
    fun triggerScanSuccessFeedback() {
        if (beepOnScan) {
            runCatching {
                val generator = toneGenerator ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).also {
                    toneGenerator = it
                }
                generator.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            }
        }
        if (vibrateOnScan) {
            vibrateOnce(durationMs = 40L, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    private fun vibrateKeypress() {
        if (!vibrateOnKeypress) return
        vibrateOnce(durationMs = 12L, amplitude = 60)
    }

    private fun vibrateOnce(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(durationMs)
        }
    }

    private companion object {
        const val DOUBLE_SPACE_WINDOW_MS = 450L
    }
}
