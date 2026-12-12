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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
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
import com.scankeys.app.ui.theme.ScanKeysColors

/**
 * Two-row utility header above the keyboard / scanner area:
 * - Row 1: Primary feature bar (Scan/Close pill, open center slot, History & Settings icons).
 * - Row 2: Compact recent scan history strip (up to 10 recent codes; collapsed when empty).
 */
@Composable
fun TopUtilityBar(
    isScannerActive: Boolean,
    isHistoryActive: Boolean,
    recentScans: List<ScanHistoryEntity>,
    onScanClick: () -> Unit,
    onRecentChipClick: (String) -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ScanKeysColors.Background)
    ) {
        // Row 1: Primary Feature Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Coral-orange Scan / Close pill button
            Surface(
                onClick = onScanClick,
                shape = RoundedCornerShape(50),
                color = ScanKeysColors.AccentOrange,
                modifier = Modifier.height(34.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = "Scan barcode or QR",
                        tint = ScanKeysColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isScannerActive) "Close" else "Scan",
                        color = ScanKeysColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Reserved open center area for upcoming quick-action feature icons
            Spacer(modifier = Modifier.weight(1f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onHistoryClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Scan history",
                        tint = if (isHistoryActive) {
                            ScanKeysColors.TextPrimary
                        } else {
                            ScanKeysColors.TextSecondary
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = ScanKeysColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Row 2: Recent Scan History Strip (collapsed when history is empty)
        if (recentScans.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(35.dp)
                    .background(ScanKeysColors.Background),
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
                        color = ScanKeysColors.KeySurface,
                        border = BorderStroke(1.dp, ScanKeysColors.ChipBorder),
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 160.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = scan.content,
                                color = ScanKeysColors.TextPrimary,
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
