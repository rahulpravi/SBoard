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
 * Supported BYOK AI providers for the optional inline rewrite assistant.
 */
enum class AiProvider(
    val displayName: String,
    val defaultModel: String
) {
    GEMINI("Google Gemini (Free)", "gemini-2.5-flash"),
    OPENROUTER("OpenRouter (:free)", "meta-llama/llama-3.3-70b-instruct:free");

    companion object {
        fun fromName(name: String?): AiProvider {
            return entries.firstOrNull { it.name == name } ?: GEMINI
        }
    }
}

/**
 * Suffix appended automatically after a scan when Batch/Auto-Suffix mode is enabled.
 */
enum class ScanSuffix(val label: String) {
    NONE("None"),
    ENTER("Enter"),
    TAB("Tab"),
    SPACE("Space"),
    COMMA("Comma");

    companion object {
        fun fromName(name: String?): ScanSuffix {
            return entries.firstOrNull { it.name == name } ?: ENTER
        }
    }
}

/**
 * Persisted SBoard visual, behavior, and modular feature-flag configuration.
 */
data class SBoardThemeConfig(
    val baseTheme: KeyboardBaseTheme = KeyboardBaseTheme.GREY,
    val accentColor: AccentColorPreset = AccentColorPreset.ORANGE,
    val beepOnScan: Boolean = true,
    val vibrateOnScan: Boolean = true,
    val vibrateOnKeypress: Boolean = true,
    val soundOnKeypress: Boolean = false,
    val autoCapitalizeSentences: Boolean = true,
    val defaultManualScan: Boolean = false,
    val showHistoryStrip: Boolean = true,
    val enableWordSuggestions: Boolean = true,
    val enableKeyPreviewPopup: Boolean = true,
    val enableEmojiPicker: Boolean = true,
    val enableSmartQrParser: Boolean = true,
    val enableClipboard: Boolean = true,
    val enableReverseQr: Boolean = true,
    val enableDoubleSpacePeriod: Boolean = true,
    val enableRecentScreenshot: Boolean = false,
    val scanSuffix: ScanSuffix = ScanSuffix.ENTER,
    val enableAiAssistant: Boolean = false,
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val aiApiKey: String = "",
    val aiModel: String = AiProvider.GEMINI.defaultModel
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

    fun setBeepOnScan(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BEEP_ON_SCAN, enabled).apply()
    }

    fun setVibrateOnScan(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATE_ON_SCAN, enabled).apply()
    }

    fun setVibrateOnKeypress(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATE_ON_KEYPRESS, enabled).apply()
    }

    fun setSoundOnKeypress(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ON_KEYPRESS, enabled).apply()
    }

    fun setAutoCapitalizeSentences(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CAPITALIZE_SENTENCES, enabled).apply()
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

    fun setEnableKeyPreviewPopup(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_KEY_PREVIEW_POPUP, enabled).apply()
    }

    fun setEnableEmojiPicker(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_EMOJI_PICKER, enabled).apply()
    }

    fun setEnableSmartQrParser(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_SMART_QR_PARSER, enabled).apply()
    }

    fun setEnableClipboard(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_CLIPBOARD, enabled).apply()
    }

    fun setEnableReverseQr(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_REVERSE_QR, enabled).apply()
    }

    fun setEnableDoubleSpacePeriod(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_DOUBLE_SPACE_PERIOD, enabled).apply()
    }

    fun setEnableRecentScreenshot(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_RECENT_SCREENSHOT, enabled).apply()
    }

    fun getLastHandledScreenshotId(): Long {
        return prefs.getLong(KEY_LAST_HANDLED_SCREENSHOT_ID, -1L)
    }

    fun setLastHandledScreenshotId(screenshotId: Long) {
        prefs.edit().putLong(KEY_LAST_HANDLED_SCREENSHOT_ID, screenshotId).apply()
    }

    fun setScanSuffix(suffix: ScanSuffix) {
        prefs.edit().putString(KEY_SCAN_SUFFIX, suffix.name).apply()
    }

    fun setEnableAiAssistant(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_AI_ASSISTANT, enabled).apply()
    }

    fun setAiProvider(provider: AiProvider) {
        val currentModel = prefs.getString(KEY_AI_MODEL, null).orEmpty()
        val isEmptyOrProviderDefault = currentModel.isBlank() ||
            AiProvider.entries.any { it.defaultModel == currentModel }
        prefs.edit().apply {
            putString(KEY_AI_PROVIDER, provider.name)
            if (isEmptyOrProviderDefault) {
                putString(KEY_AI_MODEL, provider.defaultModel)
            }
        }.apply()
    }

    fun setAiApiKey(apiKey: String) {
        prefs.edit().putString(KEY_AI_API_KEY, apiKey.trim()).apply()
    }

    fun setAiModel(model: String) {
        prefs.edit().putString(KEY_AI_MODEL, model.trim()).apply()
    }

    fun getRecentEmojis(): List<String> {
        val raw = prefs.getString(KEY_RECENT_EMOJIS, null)
        val source = if (raw.isNullOrBlank()) DEFAULT_RECENT_EMOJIS else raw
        return source.split(",", "\u001F")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_RECENT_EMOJIS)
    }

    fun recordEmojiUsed(emoji: String): List<String> {
        val clean = emoji.trim()
        if (clean.isEmpty()) return getRecentEmojis()
        val updated = (listOf(clean) + getRecentEmojis().filterNot { it == clean })
            .take(MAX_RECENT_EMOJIS)
        prefs.edit().putString(KEY_RECENT_EMOJIS, updated.joinToString(",")).apply()
        return updated
    }

    private fun readConfig(): SBoardThemeConfig {
        val legacyHaptic = prefs.getBoolean(KEY_HAPTIC_ENABLED, true)
        val provider = AiProvider.fromName(prefs.getString(KEY_AI_PROVIDER, null))
        val storedModel = prefs.getString(KEY_AI_MODEL, null)?.takeIf { it.isNotBlank() }
        return SBoardThemeConfig(
            baseTheme = KeyboardBaseTheme.fromName(prefs.getString(KEY_BASE_THEME, null)),
            accentColor = AccentColorPreset.fromName(prefs.getString(KEY_ACCENT_COLOR, null)),
            beepOnScan = prefs.getBoolean(KEY_BEEP_ON_SCAN, true),
            vibrateOnScan = prefs.getBoolean(KEY_VIBRATE_ON_SCAN, true),
            vibrateOnKeypress = prefs.getBoolean(KEY_VIBRATE_ON_KEYPRESS, legacyHaptic),
            soundOnKeypress = prefs.getBoolean(KEY_SOUND_ON_KEYPRESS, false),
            autoCapitalizeSentences = prefs.getBoolean(KEY_AUTO_CAPITALIZE_SENTENCES, true),
            defaultManualScan = prefs.getBoolean(KEY_DEFAULT_MANUAL_SCAN, false),
            showHistoryStrip = prefs.getBoolean(KEY_SHOW_HISTORY_STRIP, true),
            enableWordSuggestions = prefs.getBoolean(KEY_ENABLE_WORD_SUGGESTIONS, true),
            enableKeyPreviewPopup = prefs.getBoolean(KEY_ENABLE_KEY_PREVIEW_POPUP, true),
            enableEmojiPicker = prefs.getBoolean(KEY_ENABLE_EMOJI_PICKER, true),
            enableSmartQrParser = prefs.getBoolean(KEY_ENABLE_SMART_QR_PARSER, true),
            enableClipboard = prefs.getBoolean(KEY_ENABLE_CLIPBOARD, true),
            enableReverseQr = prefs.getBoolean(KEY_ENABLE_REVERSE_QR, true),
            enableDoubleSpacePeriod = prefs.getBoolean(KEY_ENABLE_DOUBLE_SPACE_PERIOD, true),
            enableRecentScreenshot = prefs.getBoolean(KEY_ENABLE_RECENT_SCREENSHOT, false),
            scanSuffix = ScanSuffix.fromName(prefs.getString(KEY_SCAN_SUFFIX, null)),
            enableAiAssistant = prefs.getBoolean(KEY_ENABLE_AI_ASSISTANT, false),
            aiProvider = provider,
            aiApiKey = prefs.getString(KEY_AI_API_KEY, null).orEmpty(),
            aiModel = storedModel ?: provider.defaultModel
        )
    }

    companion object {
        private const val PREFS_NAME = "sboard_preferences"
        private const val KEY_BASE_THEME = "base_theme"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val KEY_BEEP_ON_SCAN = "beep_on_scan"
        private const val KEY_VIBRATE_ON_SCAN = "vibrate_on_scan"
        private const val KEY_VIBRATE_ON_KEYPRESS = "vibrate_on_keypress"
        private const val KEY_SOUND_ON_KEYPRESS = "sound_on_keypress"
        private const val KEY_AUTO_CAPITALIZE_SENTENCES = "auto_capitalize_sentences"
        private const val KEY_DEFAULT_MANUAL_SCAN = "default_manual_scan"
        private const val KEY_SHOW_HISTORY_STRIP = "show_history_strip"
        private const val KEY_ENABLE_WORD_SUGGESTIONS = "enable_word_suggestions"
        private const val KEY_ENABLE_KEY_PREVIEW_POPUP = "enable_key_preview_popup"
        private const val KEY_ENABLE_EMOJI_PICKER = "enable_emoji_picker"
        private const val KEY_ENABLE_SMART_QR_PARSER = "enable_smart_qr_parser"
        private const val KEY_ENABLE_CLIPBOARD = "enable_clipboard"
        private const val KEY_ENABLE_REVERSE_QR = "enable_reverse_qr"
        private const val KEY_ENABLE_DOUBLE_SPACE_PERIOD = "enable_double_space_period"
        private const val KEY_ENABLE_RECENT_SCREENSHOT = "enable_recent_screenshot"
        private const val KEY_LAST_HANDLED_SCREENSHOT_ID = "last_handled_screenshot_id"
        private const val KEY_SCAN_SUFFIX = "scan_suffix"
        private const val KEY_ENABLE_AI_ASSISTANT = "enable_ai_assistant"
        private const val KEY_AI_PROVIDER = "ai_provider"
        private const val KEY_AI_API_KEY = "ai_api_key"
        private const val KEY_AI_MODEL = "ai_model"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
        private const val DEFAULT_RECENT_EMOJIS = "😂,❤️,👍,😍,🙏,🔥,😊,😭,👌,🎉,✨,😅"
        private const val MAX_RECENT_EMOJIS = 12

        @Volatile
        private var instance: ThemePreferences? = null

        fun getInstance(context: Context): ThemePreferences {
            return instance ?: synchronized(this) {
                instance ?: ThemePreferences(context).also { instance = it }
            }
        }
    }
}
