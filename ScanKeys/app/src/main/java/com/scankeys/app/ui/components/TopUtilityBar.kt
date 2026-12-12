package com.scankeys.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scankeys.app.data.ScanHistoryEntity
import com.scankeys.app.ui.theme.SBoardTheme

/**
 * Two-row utility header above the keyboard / scanner area:
 * - Row 1: Primary bar (Scan/Close pill, History Strip toggle, open slot, History & Settings icons).
 * - Row 2: Smart unified strip showing live word suggestions when typing, or recent scan chips
 *   when showHistoryStrip is ON, collapsing to 0.dp when neither applies.
 */
@Composable
fun TopUtilityBar(
    isScannerActive: Boolean,
    isHistoryActive: Boolean,
    showHistoryStrip: Boolean,
    enableWordSuggestions: Boolean,
    currentSuggestions: List<String>,
    recentScans: List<ScanHistoryEntity>,
    onScanClick: () -> Unit,
    onToggleHistoryStrip: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onRecentChipClick: (String) -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val showSuggestionsRow = enableWordSuggestions && currentSuggestions.isNotEmpty()
    val showHistoryRow = !showSuggestionsRow && showHistoryStrip && recentScans.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
    ) {
        // Row 1: Primary Feature Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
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
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = "Scan barcode or QR",
                        tint = colors.onAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isScannerActive) "Close" else "Scan",
                        color = colors.onAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // History Strip ON/OFF toggle right next to the Scan pill
            Surface(
                onClick = onToggleHistoryStrip,
                shape = RoundedCornerShape(50),
                color = if (showHistoryStrip) colors.keyPressed else colors.keySurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (showHistoryStrip) colors.accent else colors.chipBorder
                ),
                modifier = Modifier.size(30.dp)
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
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Reserved open center area for upcoming quick-action feature icons
            Spacer(modifier = Modifier.weight(1f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onHistoryClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Scan history",
                        tint = if (isHistoryActive) {
                            colors.textPrimary
                        } else {
                            colors.textSecondary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Row 2: Smart Unified Strip (Word Suggestions -> Recent Scan Chips -> Collapsed)
        when {
            showSuggestionsRow -> {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(colors.background),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(
                        items = currentSuggestions,
                        key = { index, word -> "$index-$word" }
                    ) { index, suggestion ->
                        Surface(
                            onClick = { onSuggestionClick(suggestion) },
                            shape = RoundedCornerShape(50),
                            color = colors.keySurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (index == 0) colors.accent else colors.chipBorder
                            ),
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(min = 52.dp, max = 148.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = suggestion,
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            showHistoryRow -> {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(colors.background),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = recentScans.take(10),
                        key = { it.id }
                    ) { scan ->
                        Surface(
                            onClick = { onRecentChipClick(scan.content) },
                            shape = RoundedCornerShape(50),
                            color = colors.keySurface,
                            border = BorderStroke(1.dp, colors.chipBorder),
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 160.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scan.content,
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
