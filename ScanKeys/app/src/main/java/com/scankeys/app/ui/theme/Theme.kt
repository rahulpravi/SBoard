package com.scankeys.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Exact ScanKeys dark-mode color palette.
 */
object ScanKeysColors {
    val Background = Color(0xFF1A1D24)
    val KeySurface = Color(0xFF2B303A)
    val KeyPressed = Color(0xFF3A414E)
    val AccentOrange = Color(0xFFFF5722)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9AA0A6)
    val ChipBorder = Color(0xFF424856)
    val PanelSurface = Color(0xFF222630)
}

private val ScanKeysDarkColorScheme = darkColorScheme(
    primary = ScanKeysColors.AccentOrange,
    onPrimary = ScanKeysColors.TextPrimary,
    background = ScanKeysColors.Background,
    onBackground = ScanKeysColors.TextPrimary,
    surface = ScanKeysColors.KeySurface,
    onSurface = ScanKeysColors.TextPrimary,
    surfaceVariant = ScanKeysColors.PanelSurface,
    onSurfaceVariant = ScanKeysColors.TextSecondary
)

@Composable
fun ScanKeysTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScanKeysDarkColorScheme,
        content = content
    )
}
