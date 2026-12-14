package com.scankeys.app.ui.components

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scankeys.app.R
import com.scankeys.app.ui.theme.SBoardTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ObsidianBackground = Color(0xFF0F1115)
private val ObsidianCard = Color(0xFF171A21)
private val ObsidianBorder = Color(0xFF252A34)
private val ObsidianMuted = Color(0xFF8B92A0)
private val ObsidianBodyText = Color(0xFFD0D5DF)

private const val GITHUB_REPO_URL = "https://github.com/rahulpravi/SBoard"
private const val GITHUB_ISSUES_URL = "https://github.com/rahulpravi/SBoard/issues"
private const val BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/rahulpravi5"
private const val SHARE_TEXT =
    "Check out SBoard — a fast, privacy-first Android keyboard with a built-in QR & barcode scanner: https://github.com/rahulpravi/SBoard"

/**
 * Warm indie-styled About screen highlighting SBoard's offline-first design,
 * community links, and open-source stack.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = SBoardTheme.colors
    val versionName = remember(context) { resolveAppVersionName(context) }
    var showQrDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        // Top navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Settings",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "About SBoard",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Privacy-first QR & Barcode Keyboard",
                    color = ObsidianMuted,
                    fontSize = 12.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Gradient-bordered indie hero card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            colors.accent,
                            colors.accent.copy(alpha = 0.25f)
                        )
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = colors.accent,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "SBoard logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    }

                    Text(
                        text = "Built for speed & privacy",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "No ads, no tracking. SBoard is a free, offline-first QR & barcode keyboard built with care by Rahul PR.",
                        color = ObsidianBodyText,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Button(
                        onClick = { openExternalUrl(context, BUY_ME_A_COFFEE_URL) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = "☕ Buy me a coffee",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Free ways to help section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MicroSectionHeader("FREE WAYS TO HELP")

                AboutActionCard(
                    icon = Icons.Rounded.Star,
                    iconTint = Color(0xFFF59E0B),
                    iconContainerColor = Color(0xFFF59E0B).copy(alpha = 0.14f),
                    title = "Star on GitHub",
                    subtitle = "github.com/rahulpravi/SBoard",
                    onClick = { openExternalUrl(context, GITHUB_REPO_URL) }
                )

                AboutActionCard(
                    icon = Icons.Rounded.Share,
                    iconTint = Color(0xFF10B981),
                    iconContainerColor = Color(0xFF10B981).copy(alpha = 0.14f),
                    title = "Tell a friend",
                    subtitle = "Share SBoard with others",
                    onClick = { shareAppLink(context) }
                )

                AboutActionCard(
                    icon = Icons.Rounded.BugReport,
                    iconTint = Color(0xFFEF4444),
                    iconContainerColor = Color(0xFFEF4444).copy(alpha = 0.14f),
                    title = "Report a bug",
                    subtitle = "Help make SBoard better",
                    onClick = { openExternalUrl(context, GITHUB_ISSUES_URL) }
                )
            }

            // Where to support section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MicroSectionHeader("WHERE TO SUPPORT")

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { openExternalUrl(context, BUY_ME_A_COFFEE_URL) }
                                .padding(start = 14.dp, top = 13.dp, bottom = 13.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        Color(0xFFF59E0B).copy(alpha = 0.16f),
                                        RoundedCornerShape(12.dp)
                                    )
                            ) {
                                Text(
                                    text = "☕",
                                    fontSize = 19.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Buy Me a Coffee",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "buymeacoffee.com/rahulpravi5",
                                    color = ObsidianMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Surface(
                            onClick = { showQrDialog = true },
                            shape = CircleShape,
                            color = Color(0xFF222733),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .padding(end = 14.dp)
                                .size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = "Show Buy Me a Coffee QR code",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Credits & Version card
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MicroSectionHeader("CREDITS & VERSION")

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Made by Rahul PR",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "v$versionName",
                                    color = colors.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Kotlin • Jetpack Compose • CameraX • ML Kit • ZXing • Room",
                            color = ObsidianMuted,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showQrDialog) {
        SupportQrDialog(
            onOpenLink = {
                showQrDialog = false
                openExternalUrl(context, BUY_ME_A_COFFEE_URL)
            },
            onDismiss = { showQrDialog = false }
        )
    }
}

@Composable
private fun SupportQrDialog(
    onOpenLink: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SBoardTheme.colors
    val qrBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = BUY_ME_A_COFFEE_URL) {
        value = withContext(Dispatchers.Default) {
            generateQrBitmap(BUY_ME_A_COFFEE_URL, sizePx = 512)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        shape = RoundedCornerShape(22.dp),
        titleContentColor = Color.White,
        textContentColor = ObsidianBodyText,
        title = {
            Text(
                text = "☕ Buy Me a Coffee",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    modifier = Modifier.size(210.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bitmap = qrBitmap
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = "Buy Me a Coffee QR code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "Generating QR...",
                                color = Color.DarkGray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Text(
                    text = "Scan to open buymeacoffee.com/rahulpravi5",
                    color = ObsidianMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenLink) {
                Text(
                    text = "Open Link",
                    color = ObsidianBodyText,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "Done",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun MicroSectionHeader(text: String) {
    Text(
        text = text,
        color = ObsidianMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun AboutActionCard(
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(iconContainerColor, RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = ObsidianMuted,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = ObsidianMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Suppress("DEPRECATION")
internal fun resolveAppVersionName(context: Context): String {
    return runCatching {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        packageInfo.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0"
    }.getOrDefault("1.0.0")
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun shareAppLink(context: Context) {
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, SHARE_TEXT)
        }
        val chooser = Intent.createChooser(sendIntent, "Share SBoard").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
