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
import androidx.compose.foundation.layout.fillMaxSize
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
import com.scankeys.app.ui.theme.ScanKeysColors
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
    val isUpperCase = shiftState != ShiftState.OFF

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Q-P with superscript 1-0
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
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
                .weight(1f),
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
                .weight(1f),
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
                containerColor = if (shiftActive) ScanKeysColors.AccentOrange else ScanKeysColors.KeySurface,
                iconTint = ScanKeysColors.TextPrimary,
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
                .weight(1f)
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
        if (superscript != null) {
            Text(
                text = superscript,
                color = ScanKeysColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 5.dp)
            )
        }
        Text(
            text = label,
            color = ScanKeysColors.TextPrimary,
            fontSize = 20.sp,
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
    val currentOnDelete by rememberUpdatedState(onDelete)
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(ScanKeysColors.KeySurface)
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
            tint = ScanKeysColors.TextPrimary,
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
    onGlobeClick: () -> Unit,
    onNumpadClick: (() -> Unit)?,
    onCommaClick: () -> Unit,
    onSpaceClick: () -> Unit,
    onCursorDrag: (Int) -> Unit,
    onPeriodClick: () -> Unit,
    onEnterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val stepThresholdPx = remember(density) { with(density) { 18.dp.toPx() } }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val currentOnCursorDrag by rememberUpdatedState(onCursorDrag)
    val hasNumpadToggle = onNumpadClick != null

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // ?123 / ABC toggle
        Surface(
            onClick = onModeClick,
            shape = RoundedCornerShape(8.dp),
            color = ScanKeysColors.KeySurface,
            modifier = Modifier
                .weight(if (hasNumpadToggle) 1.3f else 1.4f)
                .fillMaxHeight()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = modeLabel,
                    color = ScanKeysColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Globe IME switcher
        IconKey(
            icon = Icons.Rounded.Language,
            contentDescription = "Switch keyboard",
            containerColor = ScanKeysColors.KeySurface,
            iconTint = ScanKeysColors.TextPrimary,
            onClick = onGlobeClick,
            modifier = Modifier
                .weight(if (hasNumpadToggle) 1f else 1.05f)
                .fillMaxHeight()
        )

        // Optional 1234 Numpad toggle shown on Symbols keyboard
        if (onNumpadClick != null) {
            Surface(
                onClick = onNumpadClick,
                shape = RoundedCornerShape(8.dp),
                color = ScanKeysColors.KeySurface,
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "1234",
                        color = ScanKeysColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Comma
        Surface(
            onClick = onCommaClick,
            shape = RoundedCornerShape(8.dp),
            color = ScanKeysColors.KeySurface,
            modifier = Modifier
                .weight(if (hasNumpadToggle) 0.85f else 0.9f)
                .fillMaxHeight()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = ",",
                    color = ScanKeysColors.TextPrimary,
                    fontSize = 20.sp
                )
            }
        }

        // Spacebar labeled "SBoard" expanded to fill available width with cursor-drag support
        Surface(
            onClick = onSpaceClick,
            shape = RoundedCornerShape(8.dp),
            color = ScanKeysColors.KeySurface,
            modifier = Modifier
                .weight(if (hasNumpadToggle) 3.6f else 4.5f)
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
                    color = ScanKeysColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Period
        Surface(
            onClick = onPeriodClick,
            shape = RoundedCornerShape(8.dp),
            color = ScanKeysColors.KeySurface,
            modifier = Modifier
                .weight(if (hasNumpadToggle) 0.85f else 0.9f)
                .fillMaxHeight()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = ".",
                    color = ScanKeysColors.TextPrimary,
                    fontSize = 20.sp
                )
            }
        }

        // Coral-Orange Enter key
        IconKey(
            icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
            contentDescription = "Enter",
            containerColor = ScanKeysColors.AccentOrange,
            iconTint = ScanKeysColors.TextPrimary,
            onClick = onEnterClick,
            modifier = Modifier
                .weight(1.55f)
                .fillMaxHeight()
        )
    }
}
