package com.scankeys.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scankeys.app.ime.ShiftState
import com.scankeys.app.ui.theme.SBoardTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ROW_1 = listOf(
    "Q" to "1", "W" to "2", "E" to "3", "R" to "4", "T" to "5",
    "Y" to "6", "U" to "7", "I" to "8", "O" to "9", "P" to "0"
)
private val ROW_2 = listOf("A", "S", "D", "F", "G", "H", "J", "K", "L")
private val ROW_3 = listOf("Z", "X", "C", "V", "B", "N", "M")

/**
 * 4-row QWERTY keyboard with top-right superscript digits (long-press to insert),
 * hold-to-delete Backspace, cursor-tracking Spacebar, and Coral-Orange accents.
 */
@Composable
fun QwertyKeyboard(
    shiftState: ShiftState,
    onCharacterClick: (String) -> Unit,
    onDigitLongPress: (String) -> Unit,
    onShiftClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    onSymbolsClick: () -> Unit,
    onGlobeClick: () -> Unit,
    onSpaceClick: () -> Unit,
    onCursorDrag: (Int) -> Unit,
    onEnterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val isUpperCase = shiftState != ShiftState.OFF

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Row 1: Q-P with superscript 1-0
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            ROW_1.forEach { (letter, digit) ->
                LetterKeyWithDigit(
                    label = if (isUpperCase) letter else letter.lowercase(),
                    superscript = digit,
                    onClick = { onCharacterClick(letter) },
                    onLongClick = { onDigitLongPress(digit) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        // Row 2: A-L centered
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Spacer(modifier = Modifier.weight(0.5f))
            ROW_2.forEach { letter ->
                LetterKeyWithDigit(
                    label = if (isUpperCase) letter else letter.lowercase(),
                    superscript = null,
                    onClick = { onCharacterClick(letter) },
                    onLongClick = null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            Spacer(modifier = Modifier.weight(0.5f))
        }

        // Row 3: Shift, Z-M, Backspace (hold-to-delete)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val shiftActive = shiftState != ShiftState.OFF
            IconKey(
                icon = if (shiftState == ShiftState.CAPS_LOCK) {
                    Icons.Rounded.KeyboardCapslock
                } else {
                    Icons.Rounded.ArrowUpward
                },
                contentDescription = "Shift",
                containerColor = if (shiftActive) colors.accent else colors.secondaryKey,
                iconTint = if (shiftActive) colors.onAccent else colors.textPrimary,
                onClick = onShiftClick,
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight()
            )

            ROW_3.forEach { letter ->
                LetterKeyWithDigit(
                    label = if (isUpperCase) letter else letter.lowercase(),
                    superscript = null,
                    onClick = { onCharacterClick(letter) },
                    onLongClick = null,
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

        // Row 4: ?123, Globe, Comma, Spacebar, Period, Enter (orange bg)
        BottomControlRow(
            modeLabel = "?123",
            onModeClick = onSymbolsClick,
            onGlobeClick = onGlobeClick,
            onNumpadClick = null,
            onCommaClick = { onCharacterClick(",") },
            onSpaceClick = onSpaceClick,
            onCursorDrag = onCursorDrag,
            onPeriodClick = { onCharacterClick(".") },
            onEnterClick = onEnterClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LetterKeyWithDigit(
    label: String,
    superscript: String?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val shape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.keySurface)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.textPrimary),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        if (superscript != null) {
            Text(
                text = superscript,
                color = colors.textSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun IconKey(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Backspace key supporting both single-tap delete and hold-to-repeat deletion.
 */
@Composable
fun RepeatableBackspaceKey(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val currentOnDelete by rememberUpdatedState(onDelete)
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.secondaryKey)
            .pointerInput(Unit) {
                val pointerScope = this
                coroutineScope {
                    val repeatScope = this
                    pointerScope.awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        currentOnDelete()
                        val repeatJob = repeatScope.launch {
                            delay(380L)
                            while (true) {
                                currentOnDelete()
                                delay(55L)
                            }
                        }
                        waitForUpOrCancellation()
                        repeatJob.cancel()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Backspace",
            tint = colors.textPrimary,
            modifier = Modifier.size(21.dp)
        )
    }
}

/**
 * Shared 4th-row control bar for QWERTY and Symbols layouts.
 */
@Composable
fun BottomControlRow(
    modeLabel: String,
    onModeClick: () -> Unit,
    onGlobeClick: (() -> Unit)?,
    onNumpadClick: (() -> Unit)?,
    onCommaClick: () -> Unit,
    onSpaceClick: () -> Unit,
    onCursorDrag: (Int) -> Unit,
    onPeriodClick: () -> Unit,
    onEnterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val density = LocalDensity.current
    val stepThresholdPx = remember(density) { with(density) { 18.dp.toPx() } }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val currentOnCursorDrag by rememberUpdatedState(onCursorDrag)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // ?123 / ABC toggle
        Surface(
            onClick = onModeClick,
            shape = RoundedCornerShape(8.dp),
            color = colors.secondaryKey,
            modifier = Modifier
                .weight(1.4f)
                .fillMaxHeight()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = modeLabel,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (onNumpadClick != null) {
            // Symbols bottom row order: ABC | , | [1 2 / 3 4] | SBoard | . | Enter
            PunctuationKey(
                label = ",",
                onClick = onCommaClick,
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
            )
            NumpadGridToggleKey(
                onClick = onNumpadClick,
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
            )
        } else {
            // QWERTY bottom row order: ?123 | Globe | , | SBoard | . | Enter
            if (onGlobeClick != null) {
                IconKey(
                    icon = Icons.Rounded.Language,
                    contentDescription = "Switch keyboard",
                    containerColor = colors.secondaryKey,
                    iconTint = colors.textPrimary,
                    onClick = onGlobeClick,
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                )
            }
            PunctuationKey(
                label = ",",
                onClick = onCommaClick,
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
            )
        }

        // Spacebar labeled "SBoard" with horizontal cursor-drag support
        Surface(
            onClick = onSpaceClick,
            shape = RoundedCornerShape(8.dp),
            color = colors.keySurface,
            modifier = Modifier
                .weight(4.5f)
                .fillMaxHeight()
                .pointerInput(stepThresholdPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onDragEnd = { dragAccumulator = 0f },
                        onDragCancel = { dragAccumulator = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragAccumulator += dragAmount
                            val steps = (dragAccumulator / stepThresholdPx).toInt()
                            if (steps != 0) {
                                dragAccumulator -= steps * stepThresholdPx
                                currentOnCursorDrag(steps)
                            }
                        }
                    )
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "SBoard",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        PunctuationKey(
            label = ".",
            onClick = onPeriodClick,
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight()
        )

        // Accent Enter key
        IconKey(
            icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
            contentDescription = "Enter",
            containerColor = colors.accent,
            iconTint = colors.onAccent,
            onClick = onEnterClick,
            modifier = Modifier
                .weight(1.55f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun PunctuationKey(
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
                fontSize = 20.sp
            )
        }
    }
}

/**
 * Compact Gboard-style 2x2 stacked Numpad toggle key ("1 2" / "3 4").
 */
@Composable
private fun NumpadGridToggleKey(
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = "1 2",
                    color = colors.textPrimary,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "3 4",
                    color = colors.textPrimary,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
