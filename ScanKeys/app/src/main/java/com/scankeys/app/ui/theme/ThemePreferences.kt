package com.scankeys.app.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Keyboard surface palettes (Black AMOLED, Grey Slate, White Light).
 */
enum class KeyboardBaseTheme(
    val label: String,
    val background: Color,
    val keycap: Color,
    val keycapPressed: Color,
    val secondaryKey: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val border: Color,
    val isLight: Boolean
) {
    BLACK(
        label = "Black",
        background = Color(0xFF000000),
        keycap = Color(0xFF1A1A1E),
        keycapPressed = Color(0xFF2C2C32),
        secondaryKey = Color(0xFF141418),
        primaryText = Color(0xFFFFFFFF),
        secondaryText = Color(0xFF8E8E93),
        border = Color(0xFF2A2A2E),
        isLight = false
    ),
    GREY(
        label = "Grey",
        background = Color(0xFF1A1D24),
        keycap = Color(0xFF2B303A),
        keycapPressed = Color(0xFF3B4252),
        secondaryKey = Color(0xFF222630),
        primaryText = Color(0xFFFFFFFF),
        secondaryText = Color(0xFF9AA0A6),
        border = Color(0xFF3A404D),
        isLight = false
    ),
    WHITE(
        label = "White",
        background = Color(0xFFECEFF4),
        keycap = Color(0xFFFFFFFF),
        keycapPressed = Color(0xFFE2E8F0),
        secondaryKey = Color(0xFFDFE4EC),
        primaryText = Color(0xFF1A1D24),
        secondaryText = Color(0xFF5F6368),
        border = Color(0xFFCBD5E1),
        isLight = true
    );

    companion object {
        fun fromName(name: String?): KeyboardBaseTheme {
            return entries.firstOrNull { it.name == name } ?: GREY
        }
    }
}

/**
 * Accent color presets applied exclusively to Scan/Close pill, active Shift,
 * Enter key, scanner highlights, and Setup/Settings active controls.
 */
enum class AccentColorPreset(
    val label: String,
    val color: Color
) {
    ORANGE("Orange", Color(0xFFFF5722)),
    BLUE("Blue", Color(0xFF2563EB)),
    EMERALD("Green", Color(0xFF10B981)),
    VIOLET("Purple", Color(0xFF8B5CF6)),
    CRIMSON("Red", Color(0xFFEF4444)),
    AMBER("Amber", Color(0xFFF59E0B)),
    TEAL("Teal", Color(0xFF06B6D4));

    companion object {
        fun fromName(name: String?): AccentColorPreset {
            return entries.firstOrNull { it.name == name } ?: ORANGE
        }
    }
}

/**
 * Persisted SBoard visual and behavior configuration.
 */
data class SBoardThemeConfig(
    val baseTheme: KeyboardBaseTheme = KeyboardBaseTheme.GREY,
    val accentColor: AccentColorPreset = AccentColorPreset.ORANGE,
    val hapticEnabled: Boolean = true,
    val defaultManualScan: Boolean = false,
    val showHistoryStrip: Boolean = true,
    val enableWordSuggestions: Boolean = true
)

/**
 * SharedPreferences-backed preferences store exposing a reactive StateFlow
 * so changes in Settings update both MainActivity and the IME service live.
 */
class ThemePreferences private constructor(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _config = MutableStateFlow(readConfig())
    val config: StateFlow<SBoardThemeConfig> = _config.asStateFlow()

    // Retain a strong reference because SharedPreferences holds listeners weakly
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _config.value = readConfig()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun refresh() {
        _config.value = readConfig()
    }

    fun setBaseTheme(theme: KeyboardBaseTheme) {
        prefs.edit().putString(KEY_BASE_THEME, theme.name).apply()
    }

    fun setAccentColor(preset: AccentColorPreset) {
        prefs.edit().putString(KEY_ACCENT_COLOR, preset.name).apply()
    }

    fun setHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, enabled).apply()
    }

    fun setDefaultManualScan(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEFAULT_MANUAL_SCAN, enabled).apply()
    }

    fun setShowHistoryStrip(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_HISTORY_STRIP, enabled).apply()
    }

    fun setEnableWordSuggestions(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_WORD_SUGGESTIONS, enabled).apply()
    }

    private fun readConfig(): SBoardThemeConfig {
        return SBoardThemeConfig(
            baseTheme = KeyboardBaseTheme.fromName(prefs.getString(KEY_BASE_THEME, null)),
            accentColor = AccentColorPreset.fromName(prefs.getString(KEY_ACCENT_COLOR, null)),
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
            defaultManualScan = prefs.getBoolean(KEY_DEFAULT_MANUAL_SCAN, false),
            showHistoryStrip = prefs.getBoolean(KEY_SHOW_HISTORY_STRIP, true),
            enableWordSuggestions = prefs.getBoolean(KEY_ENABLE_WORD_SUGGESTIONS, true)
        )
    }

    companion object {
        private const val PREFS_NAME = "sboard_preferences"
        private const val KEY_BASE_THEME = "base_theme"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val KEY_DEFAULT_MANUAL_SCAN = "default_manual_scan"
        private const val KEY_SHOW_HISTORY_STRIP = "show_history_strip"
        private const val KEY_ENABLE_WORD_SUGGESTIONS = "enable_word_suggestions"

        @Volatile
        private var instance: ThemePreferences? = null

        fun getInstance(context: Context): ThemePreferences {
            return instance ?: synchronized(this) {
                instance ?: ThemePreferences(context).also { instance = it }
            }
        }
    }
}
