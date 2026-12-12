package com.scankeys.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Resolved SBoard theme palette provided via LocalSBoardColors.
 */
@Immutable
data class SBoardColors(
    val background: Color,
    val keySurface: Color,
    val keyPressed: Color,
    val secondaryKey: Color,
    val accent: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chipBorder: Color,
    val isLight: Boolean
) {
    companion object {
        fun fromConfig(config: SBoardThemeConfig): SBoardColors {
            val base = config.baseTheme
            return SBoardColors(
                background = base.background,
                keySurface = base.keycap,
                keyPressed = base.keycapPressed,
                secondaryKey = base.secondaryKey,
                accent = config.accentColor.color,
                onAccent = Color.White,
                textPrimary = base.primaryText,
                textSecondary = base.secondaryText,
                chipBorder = base.border,
                isLight = base.isLight
            )
        }
    }
}

val LocalSBoardColors = staticCompositionLocalOf {
    SBoardColors.fromConfig(SBoardThemeConfig())
}

object SBoardTheme {
    val colors: SBoardColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSBoardColors.current
}

@Composable
fun ScanKeysTheme(
    config: SBoardThemeConfig = SBoardThemeConfig(),
    content: @Composable () -> Unit
) {
    val colors = remember(config) { SBoardColors.fromConfig(config) }

    val colorScheme = remember(colors) {
        if (colors.isLight) {
            lightColorScheme(
                primary = colors.accent,
                onPrimary = colors.onAccent,
                background = colors.background,
                onBackground = colors.textPrimary,
                surface = colors.keySurface,
                onSurface = colors.textPrimary,
                surfaceVariant = colors.secondaryKey,
                onSurfaceVariant = colors.textSecondary
            )
        } else {
            darkColorScheme(
                primary = colors.accent,
                onPrimary = colors.onAccent,
                background = colors.background,
                onBackground = colors.textPrimary,
                surface = colors.keySurface,
                onSurface = colors.textPrimary,
                surfaceVariant = colors.secondaryKey,
                onSurfaceVariant = colors.textSecondary
            )
        }
    }

    CompositionLocalProvider(LocalSBoardColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
