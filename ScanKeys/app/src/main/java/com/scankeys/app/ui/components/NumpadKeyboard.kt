package com.scankeys.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scankeys.app.ui.theme.SBoardTheme

/**
 * 4x4 big Numpad layout accessible from Symbols (?123) mode:
 * Row 1: 1 | 2 | 3 | ABC
 * Row 2: 4 | 5 | 6 | , (long-press ?123)
 * Row 3: 7 | 8 | 9 | Backspace (hold-to-delete)
 * Row 4: . | 0 | Space | Enter (Coral-Orange)
 */
@Composable
fun NumpadKeyboard(
    onKeyClick: (String) -> Unit,
    onAbcClick: () -> Unit,
    onSymbolsClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    onSpaceClick: () -> Unit,
    onEnterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: 1 | 2 | 3 | ABC
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("1", "2", "3").forEach { digit ->
                NumpadDigitKey(
                    label = digit,
                    onClick = { onKeyClick(digit) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            NumpadActionKey(
                label = "ABC",
                onClick = onAbcClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 2: 4 | 5 | 6 | , (long-press ?123)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("4", "5", "6").forEach { digit ->
                NumpadDigitKey(
                    label = digit,
                    onClick = { onKeyClick(digit) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            NumpadCommaKey(
                onClick = { onKeyClick(",") },
                onLongClick = onSymbolsClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 3: 7 | 8 | 9 | Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("7", "8", "9").forEach { digit ->
                NumpadDigitKey(
                    label = digit,
                    onClick = { onKeyClick(digit) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            RepeatableBackspaceKey(
                onDelete = onBackspaceClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 4: . | 0 | Space | Enter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NumpadDigitKey(
                label = ".",
                onClick = { onKeyClick(".") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            NumpadDigitKey(
                label = "0",
                onClick = { onKeyClick("0") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            IconKey(
                icon = Icons.Rounded.SpaceBar,
                contentDescription = "Space",
                containerColor = colors.keySurface,
                iconTint = colors.textPrimary,
                onClick = onSpaceClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            IconKey(
                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                contentDescription = "Enter",
                containerColor = colors.accent,
                iconTint = colors.onAccent,
                onClick = onEnterClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun NumpadDigitKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = colors.keySurface,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun NumpadActionKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = colors.secondaryKey,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumpadCommaKey(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val shape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.secondaryKey)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.textPrimary),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Text(
            text = "?123",
            color = colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 6.dp)
        )
        Text(
            text = ",",
            color = colors.textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}
