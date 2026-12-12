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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.scankeys.app.ui.theme.ScanKeysColors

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
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: 1 | 2 | 3 | ABC
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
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
                .weight(1f),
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
                .weight(1f),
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
                .weight(1f),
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
                containerColor = ScanKeysColors.KeySurface,
                iconTint = ScanKeysColors.TextPrimary,
                onClick = onSpaceClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            IconKey(
                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                contentDescription = "Enter",
                containerColor = ScanKeysColors.AccentOrange,
                iconTint = ScanKeysColors.TextPrimary,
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = ScanKeysColors.KeySurface,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = ScanKeysColors.TextPrimary,
                fontSize = 24.sp,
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = ScanKeysColors.KeySurface,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = ScanKeysColors.TextPrimary,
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
    val shape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shape)
            .background(ScanKeysColors.KeySurface)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = ScanKeysColors.TextPrimary),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Text(
            text = "?123",
            color = ScanKeysColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 6.dp)
        )
        Text(
            text = ",",
            color = ScanKeysColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}
