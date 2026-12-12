package com.scankeys.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import com.scankeys.app.ui.theme.ScanKeysColors

/**
 * Always-visible utility bar above the keyboard / scanner area.
 * Left: Coral-orange "Scan" pill button.
 * Center-left: Outlined pill chip with the most recently scanned code.
 * Right: History and Settings icon buttons.
 */
@Composable
fun TopUtilityBar(
    isScannerActive: Boolean,
    isHistoryActive: Boolean,
    recentScanText: String?,
    onScanClick: () -> Unit,
    onRecentChipClick: (String) -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            // Coral-orange Scan pill button
            Surface(
                onClick = onScanClick,
                shape = RoundedCornerShape(50),
                color = ScanKeysColors.AccentOrange,
                modifier = Modifier.height(36.dp)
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

            if (!recentScanText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                // Outlined pill chip showing the most recent scan; tap to commit immediately
                Surface(
                    onClick = { onRecentChipClick(recentScanText) },
                    shape = RoundedCornerShape(50),
                    color = ScanKeysColors.Background,
                    border = BorderStroke(1.dp, ScanKeysColors.ChipBorder),
                    modifier = Modifier
                        .height(34.dp)
                        .widthIn(max = 165.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = recentScanText,
                            color = ScanKeysColors.TextPrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onHistoryClick,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "Scan history",
                    tint = if (isHistoryActive) ScanKeysColors.TextPrimary else ScanKeysColors.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = ScanKeysColors.TextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
