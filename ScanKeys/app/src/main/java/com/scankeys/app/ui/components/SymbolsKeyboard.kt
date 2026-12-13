package com.scankeys.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scankeys.app.ime.KeyPreviewState
import com.scankeys.app.ime.SymbolPage
import com.scankeys.app.ui.theme.SBoardTheme

private val PRIMARY_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val PRIMARY_ROW_2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
private val PRIMARY_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

private val SECONDARY_ROW_1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ")
private val SECONDARY_ROW_2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
private val SECONDARY_ROW_3 = listOf("%", "©", "®", "™", "[", "]", "<", ">")

/**
 * 4-row ?123 Symbols & Digits keyboard layout.
 */
@Composable
fun SymbolsKeyboard(
    symbolPage: SymbolPage,
    onSymbolClick: (String) -> Unit,
    onTogglePage: () -> Unit,
    onBackspaceClick: () -> Unit,
    onAbcClick: () -> Unit,
    onNumpadClick: () -> Unit,
    onSpaceClick: () -> Unit,
    onCursorDrag: (Int) -> Unit,
    onEnterClick: () -> Unit,
    onKeyPreviewChange: (KeyPreviewState?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val row1 = if (symbolPage == SymbolPage.PRIMARY) PRIMARY_ROW_1 else SECONDARY_ROW_1
    val row2 = if (symbolPage == SymbolPage.PRIMARY) PRIMARY_ROW_2 else SECONDARY_ROW_2
    val row3 = if (symbolPage == SymbolPage.PRIMARY) PRIMARY_ROW_3 else SECONDARY_ROW_3
    val pageToggleLabel = if (symbolPage == SymbolPage.PRIMARY) "=\\<" else "?123"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Row 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            row1.forEach { symbol ->
                SymbolKey(
                    label = symbol,
                    onClick = { onSymbolClick(symbol) },
                    onKeyPreviewChange = onKeyPreviewChange,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        // Row 2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            row2.forEach { symbol ->
                SymbolKey(
                    label = symbol,
                    onClick = { onSymbolClick(symbol) },
                    onKeyPreviewChange = onKeyPreviewChange,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        // Row 3: Page toggle + symbols + Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                onClick = onTogglePage,
                shape = RoundedCornerShape(8.dp),
                color = colors.secondaryKey,
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = pageToggleLabel,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            row3.forEach { symbol ->
                SymbolKey(
                    label = symbol,
                    onClick = { onSymbolClick(symbol) },
                    onKeyPreviewChange = onKeyPreviewChange,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            RepeatableBackspaceKey(
                onDelete = onBackspaceClick,
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight()
            )
        }

        // Row 4: ABC | , | [1 2 / 3 4] | SBoard | . | Enter
        BottomControlRow(
            modeLabel = "ABC",
            onModeClick = onAbcClick,
            onGlobeClick = null,
            onNumpadClick = onNumpadClick,
            onCommaClick = { onSymbolClick(",") },
            onSpaceClick = onSpaceClick,
            onCursorDrag = onCursorDrag,
            onPeriodClick = { onSymbolClick(".") },
            onEnterClick = onEnterClick,
            onKeyPreviewChange = onKeyPreviewChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
    }
}

@Composable
private fun SymbolKey(
    label: String,
    onClick: () -> Unit,
    onKeyPreviewChange: (KeyPreviewState?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    PreviewableKey(
        previewLabel = label,
        longPressPreviewLabel = null,
        backgroundColor = colors.keySurface,
        onKeyPreviewChange = onKeyPreviewChange,
        onClick = onClick,
        onLongClick = null,
        modifier = modifier
    ) {
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}
