package com.scankeys.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scankeys.app.data.RecentScreenshot
import com.scankeys.app.data.ScanHistoryEntity
import com.scankeys.app.ime.SmartQrChip
import com.scankeys.app.ui.theme.SBoardTheme
import com.scankeys.app.ui.theme.ScanSuffix

/**
 * Two-row utility header above the keyboard / scanner area:
 * - Row 1: Primary bar with feature-flagged icons (Emoji, Clipboard, Make QR, History, Settings),
 *   or merged scanner controls (Auto/Manual, Auto-Suffix, Flashlight) when scanner is active.
 * - Row 2: Smart unified strip (fixed 36.dp height while typing so the keyboard never jumps),
 *   showing Word Suggestions, Recent Screenshot Chip, Smart UPI/Wi-Fi QR Chips,
 *   Recent Scan Chips, or a Quick Emoji Strip fallback.
 */
@Composable
fun TopUtilityBar(
    isScannerActive: Boolean,
    isHistoryActive: Boolean,
    isEmojiActive: Boolean,
    isClipboardActive: Boolean,
    isQrGeneratorActive: Boolean,
    isAiActive: Boolean,
    showHistoryStrip: Boolean,
    enableWordSuggestions: Boolean,
    enableEmojiPicker: Boolean,
    enableSmartQrParser: Boolean,
    enableClipboard: Boolean,
    enableReverseQr: Boolean,
    enableAiAssistant: Boolean,
    enableRecentScreenshot: Boolean,
    hasInputText: Boolean,
    isManualScanMode: Boolean,
    autoEnterEnabled: Boolean,
    scanSuffix: ScanSuffix,
    flashlightEnabled: Boolean,
    currentSuggestions: List<String>,
    smartQrChips: List<SmartQrChip>,
    recentScreenshot: RecentScreenshot?,
    recentScans: List<ScanHistoryEntity>,
    recentEmojis: List<String>,
    onScanClick: () -> Unit,
    onToggleHistoryStrip: () -> Unit,
    onToggleManualScanMode: () -> Unit,
    onToggleAutoEnter: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onEmojiClick: () -> Unit,
    onClipboardClick: () -> Unit,
    onReverseQrClick: () -> Unit,
    onAiClick: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onScreenshotClick: (RecentScreenshot) -> Unit,
    onDismissScreenshot: (RecentScreenshot) -> Unit,
    onSmartQrChipClick: (SmartQrChip) -> Unit,
    onDismissSmartQr: () -> Unit,
    onRecentChipClick: (String) -> Unit,
    onQuickEmojiClick: (String) -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val hasSmartQrChips = enableSmartQrParser && smartQrChips.isNotEmpty()
    val activeScreenshot = if (enableRecentScreenshot) recentScreenshot else null
    val hasQuickEmojiFallback = enableEmojiPicker && recentEmojis.isNotEmpty()
    val showRow2 = !isScannerActive && (
        enableWordSuggestions ||
            showHistoryStrip ||
            hasSmartQrChips ||
            activeScreenshot != null ||
            hasQuickEmojiFallback
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
    ) {
        // Row 1: Primary Feature Bar (40.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Accent Scan / Close pill button
            Surface(
                onClick = onScanClick,
                shape = RoundedCornerShape(50),
                color = colors.accent,
                modifier = Modifier.height(30.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = if (isScannerActive) "Close scanner" else "Scan barcode or QR",
                        tint = colors.onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isScannerActive) "Close" else "Scan",
                        color = colors.onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (isScannerActive) {
                Spacer(modifier = Modifier.weight(1f))

                // Scanner controls merged directly into Row 1
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScannerTogglePill(
                        text = if (isManualScanMode) "Manual" else "Auto",
                        isActive = isManualScanMode,
                        onClick = onToggleManualScanMode
                    )

                    val suffixLabel = if (scanSuffix == ScanSuffix.NONE) {
                        if (autoEnterEnabled) "Batch: ON" else "Batch"
                    } else {
                        if (autoEnterEnabled) "Auto-${scanSuffix.label}: ON" else "Auto-${scanSuffix.label}"
                    }
                    ScannerTogglePill(
                        text = suffixLabel,
                        isActive = autoEnterEnabled,
                        onClick = onToggleAutoEnter
                    )

                    IconButton(
                        onClick = onToggleFlashlight,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (flashlightEnabled) {
                                Icons.Rounded.FlashlightOn
                            } else {
                                Icons.Rounded.FlashlightOff
                            },
                            contentDescription = "Toggle flashlight",
                            tint = if (flashlightEnabled) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(5.dp))

                // History Strip ON/OFF toggle right next to the Scan pill
                Surface(
                    onClick = onToggleHistoryStrip,
                    shape = RoundedCornerShape(50),
                    color = if (showHistoryStrip) colors.keyPressed else colors.keySurface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (showHistoryStrip) colors.accent else colors.chipBorder
                    ),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ViewStream,
                            contentDescription = if (showHistoryStrip) {
                                "Hide recent scans strip"
                            } else {
                                "Show recent scans strip"
                            },
                            tint = if (showHistoryStrip) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Feature-flagged utility icons + History + Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    if (enableEmojiPicker) {
                        UtilityIconButton(
                            icon = Icons.Rounded.EmojiEmotions,
                            contentDescription = "Emoji picker",
                            isActive = isEmojiActive,
                            onClick = onEmojiClick
                        )
                    }
                    if (enableClipboard) {
                        UtilityIconButton(
                            icon = Icons.Rounded.ContentPaste,
                            contentDescription = "Clipboard snippets",
                            isActive = isClipboardActive,
                            onClick = onClipboardClick
                        )
                    }
                    AnimatedUtilityIconButton(
                        visible = enableReverseQr && (hasInputText || isQrGeneratorActive),
                        icon = Icons.Rounded.QrCode2,
                        contentDescription = "Text to QR",
                        isActive = isQrGeneratorActive,
                        onClick = onReverseQrClick
                    )
                    AnimatedUtilityIconButton(
                        visible = enableAiAssistant && (hasInputText || isAiActive),
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "AI rewrite",
                        isActive = isAiActive,
                        onClick = onAiClick
                    )
                    UtilityIconButton(
                        icon = Icons.Rounded.History,
                        contentDescription = "Scan history",
                        isActive = isHistoryActive,
                        onClick = onHistoryClick
                    )
                    UtilityIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        isActive = false,
                        onClick = onSettingsClick
                    )
                }
            }
        }

        // Row 2: Fixed 36.dp unified strip (collapsed only in Scanner mode or when both toggles are OFF)
        if (showRow2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(colors.background),
                contentAlignment = Alignment.CenterStart
            ) {
                when {
                    enableWordSuggestions && currentSuggestions.isNotEmpty() -> {
                        LazyRow(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(
                                items = currentSuggestions,
                                key = { index, word -> "$index-$word" }
                            ) { index, suggestion ->
                                StripPillChip(
                                    text = suggestion,
                                    highlighted = index == 0,
                                    maxWidthDp = 148,
                                    onClick = { onSuggestionClick(suggestion) }
                                )
                            }
                        }
                    }

                    activeScreenshot != null -> {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RecentScreenshotPillChip(
                                screenshot = activeScreenshot,
                                onClick = { onScreenshotClick(activeScreenshot) },
                                onDismiss = { onDismissScreenshot(activeScreenshot) }
                            )
                        }
                    }

                    hasSmartQrChips -> {
                        LazyRow(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(
                                items = smartQrChips,
                                key = { index, chip -> "$index-${chip.label}" }
                            ) { index, chip ->
                                StripPillChip(
                                    text = chip.label,
                                    highlighted = index == 0,
                                    maxWidthDp = 190,
                                    onClick = { onSmartQrChipClick(chip) }
                                )
                            }
                            item(key = "dismiss_smart_qr") {
                                Surface(
                                    onClick = onDismissSmartQr,
                                    shape = RoundedCornerShape(50),
                                    color = colors.secondaryKey,
                                    border = BorderStroke(1.dp, colors.chipBorder),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss QR chips",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    showHistoryStrip && recentScans.isNotEmpty() -> {
                        LazyRow(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(
                                items = recentScans.take(10),
                                key = { it.id }
                            ) { scan ->
                                StripPillChip(
                                    text = scan.content,
                                    highlighted = false,
                                    maxWidthDp = 160,
                                    onClick = { onRecentChipClick(scan.content) }
                                )
                            }
                        }
                    }

                    hasQuickEmojiFallback -> {
                        QuickEmojiStrip(
                            emojis = recentEmojis.take(9),
                            onEmojiClick = onQuickEmojiClick
                        )
                    }

                    else -> {
                        // Reserve the 36.dp height when empty so keyboard height never shifts
                        Spacer(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerTogglePill(
    text: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val colors = SBoardTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (isActive) colors.keyPressed else colors.keySurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) colors.accent else colors.chipBorder
        ),
        modifier = Modifier.height(28.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (isActive) colors.textPrimary else colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun RowScope.AnimatedUtilityIconButton(
    visible: Boolean,
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(150)) +
            expandHorizontally(animationSpec = tween(150)),
        exit = fadeOut(animationSpec = tween(150)) +
            shrinkHorizontally(animationSpec = tween(150))
    ) {
        UtilityIconButton(
            icon = icon,
            contentDescription = contentDescription,
            isActive = isActive,
            onClick = onClick
        )
    }
}

@Composable
private fun UtilityIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val colors = SBoardTheme.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(28.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) colors.accent else colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun StripPillChip(
    text: String,
    highlighted: Boolean,
    maxWidthDp: Int,
    onClick: () -> Unit
) {
    val colors = SBoardTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = colors.keySurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) colors.accent else colors.chipBorder
        ),
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 48.dp, max = maxWidthDp.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentScreenshotPillChip(
    screenshot: RecentScreenshot,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SBoardTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.keySurface,
        border = BorderStroke(1.dp, colors.accent),
        modifier = Modifier.fillMaxHeight()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxHeight()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onClick)
                    .padding(start = 4.dp, end = 4.dp)
            ) {
                if (screenshot.thumbnail != null) {
                    Image(
                        bitmap = screenshot.thumbnail,
                        contentDescription = "Screenshot thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.secondaryKey)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.secondaryKey)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Screenshot thumbnail",
                            tint = colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Screenshot",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onDismiss)
                    .padding(start = 3.dp, end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss screenshot",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickEmojiStrip(
    emojis: List<String>,
    onEmojiClick: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        emojis.forEach { emoji ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onEmojiClick(emoji) }
            ) {
                Text(
                    text = emoji,
                    fontSize = 20.sp
                )
            }
        }
    }
}
