package com.scankeys.app.ime

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import com.scankeys.app.MainActivity

/**
 * Encapsulates all InputConnection text editing, cursor movement,
 * IME switching, and haptic feedback actions for ScanKeysImeService.
 */
class ImeActionHandler(
    private val service: InputMethodService
) {
    @Volatile
    var hapticEnabled: Boolean = true

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = service.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            service.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /**
     * Commits text into the currently focused editor and provides subtle key feedback.
     */
    fun commitText(text: String, haptic: Boolean = true) {
        val ic = service.currentInputConnection ?: return
        ic.commitText(text, 1)
        if (haptic) {
            triggerHaptic(isScanSuccess = false)
        }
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
     * Replaces the partial word before the cursor with the selected suggestion and a trailing space.
     */
    fun commitSuggestion(suggestion: String) {
        val ic = service.currentInputConnection ?: return
        val currentWord = getCurrentWordBeforeCursor()
        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        ic.commitText("$suggestion ", 1)
        triggerHaptic(isScanSuccess = false)
    }

    /**
     * Deletes the active selection or one character before the cursor.
     */
    fun deleteBackward(haptic: Boolean = true) {
        val ic = service.currentInputConnection ?: return
        val selectedText = ic.getSelectedText(0)
        if (!selectedText.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        if (haptic) {
            triggerHaptic(isScanSuccess = false)
        }
    }

    /**
     * Dispatches either a newline or the editor's IME action (Search, Send, Done, etc.).
     */
    fun performEnter(haptic: Boolean = true) {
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

        if (haptic) {
            triggerHaptic(isScanSuccess = false)
        }
    }

    /**
     * Moves the text cursor left (negative steps) or right (positive steps)
     * in response to horizontal spacebar drag gestures.
     */
    fun moveCursor(steps: Int) {
        if (steps == 0) return
        val ic = service.currentInputConnection ?: return
        val keyCode = if (steps < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        val count = kotlin.math.abs(steps)

        repeat(count) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
        triggerHaptic(isScanSuccess = false)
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
     * Triggers subtle haptic feedback for key presses or barcode detection.
     */
    fun triggerHaptic(isScanSuccess: Boolean) {
        if (!hapticEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        val durationMs = if (isScanSuccess) 35L else 12L
        val amplitude = if (isScanSuccess) 180 else 60
        vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    }
}
