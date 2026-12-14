package com.scankeys.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.scankeys.app.data.AiConfig
import com.scankeys.app.data.AiRewriteClient
import com.scankeys.app.data.RecentScreenshotHelper
import com.scankeys.app.ui.components.AboutScreen
import com.scankeys.app.ui.components.resolveAppVersionName
import com.scankeys.app.ui.theme.AccentColorPreset
import com.scankeys.app.ui.theme.AiProvider
import com.scankeys.app.ui.theme.KeyboardBaseTheme
import com.scankeys.app.ui.theme.SBoardTheme
import com.scankeys.app.ui.theme.SBoardThemeConfig
import com.scankeys.app.ui.theme.ScanKeysTheme
import com.scankeys.app.ui.theme.ScanSuffix
import com.scankeys.app.ui.theme.ThemePreferences
import kotlinx.coroutines.launch

private enum class MainTab {
    SETUP,
    SETTINGS
}

/**
 * SBoard Onboarding (Setup) & Appearance/Behavior Settings activity.
 * Supports launching directly to the Settings tab via EXTRA_OPEN_SETTINGS.
 */
class MainActivity : ComponentActivity() {

    private lateinit var themePreferences: ThemePreferences
    private var activeTab by mutableStateOf(MainTab.SETUP)
    private var showAboutScreen by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        themePreferences = ThemePreferences.getInstance(this)
        updateTabFromIntent(intent)

        setContent {
            val themeConfig by themePreferences.config.collectAsState()
            ScanKeysTheme(config = themeConfig) {
                SyncSystemBars(isAboutOpen = showAboutScreen)
                MainScreen(
                    activeTab = activeTab,
                    showAboutScreen = showAboutScreen,
                    onTabSelected = {
                        showAboutScreen = false
                        activeTab = it
                    },
                    onOpenAbout = { showAboutScreen = true },
                    onCloseAbout = { showAboutScreen = false },
                    themeConfig = themeConfig,
                    themePreferences = themePreferences
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateTabFromIntent(intent)
    }

    private fun updateTabFromIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true) {
            showAboutScreen = false
            activeTab = MainTab.SETTINGS
        }
    }

    companion object {
        const val EXTRA_OPEN_SETTINGS = "extra_open_settings"
    }
}

@Composable
private fun SyncSystemBars(isAboutOpen: Boolean) {
    val colors = SBoardTheme.colors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val barBg = if (isAboutOpen) Color(0xFF0F1115) else colors.background
            val navBg = if (isAboutOpen) Color(0xFF0F1115) else colors.secondaryKey
            val useLightIcons = !isAboutOpen && colors.isLight
            @Suppress("DEPRECATION")
            window.statusBarColor = barBg.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = navBg.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = useLightIcons
                isAppearanceLightNavigationBars = useLightIcons
            }
        }
    }
}

@Composable
private fun MainScreen(
    activeTab: MainTab,
    showAboutScreen: Boolean,
    onTabSelected: (MainTab) -> Unit,
    onOpenAbout: () -> Unit,
    onCloseAbout: () -> Unit,
    themeConfig: SBoardThemeConfig,
    themePreferences: ThemePreferences
) {
    val colors = SBoardTheme.colors

    Scaffold(
        containerColor = if (showAboutScreen) Color(0xFF0F1115) else colors.background,
        bottomBar = {
            if (!showAboutScreen) {
                NavigationBar(
                    containerColor = colors.secondaryKey,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = activeTab == MainTab.SETUP,
                        onClick = { onTabSelected(MainTab.SETUP) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = "Setup"
                            )
                        },
                        label = { Text("Setup", fontWeight = FontWeight.Medium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onAccent,
                            selectedTextColor = colors.textPrimary,
                            indicatorColor = colors.accent,
                            unselectedIconColor = colors.textSecondary,
                            unselectedTextColor = colors.textSecondary
                        )
                    )
                    NavigationBarItem(
                        selected = activeTab == MainTab.SETTINGS,
                        onClick = { onTabSelected(MainTab.SETTINGS) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings"
                            )
                        },
                        label = { Text("Settings", fontWeight = FontWeight.Medium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onAccent,
                            selectedTextColor = colors.textPrimary,
                            indicatorColor = colors.accent,
                            unselectedIconColor = colors.textSecondary,
                            unselectedTextColor = colors.textSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        if (showAboutScreen) {
            AboutScreen(
                onBack = onCloseAbout,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            when (activeTab) {
                MainTab.SETUP -> SetupTab(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )

                MainTab.SETTINGS -> SettingsTab(
                    themeConfig = themeConfig,
                    themePreferences = themePreferences,
                    onOpenAbout = onOpenAbout,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun SetupTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = SBoardTheme.colors

    var isImeEnabled by remember { mutableStateOf(checkImeEnabled(context)) }
    var isImeSelected by remember { mutableStateOf(checkImeSelected(context)) }
    var hasCameraPermission by remember { mutableStateOf(checkCameraPermission(context)) }
    var testInput by remember { mutableStateOf("") }

    fun refreshStatus() {
        isImeEnabled = checkImeEnabled(context)
        isImeSelected = checkImeSelected(context)
        hasCameraPermission = checkCameraPermission(context)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Refresh setup status whenever user returns from System Settings or IME picker
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val completedSteps = listOf(isImeEnabled, isImeSelected, hasCameraPermission).count { it }
    val animatedProgress by animateFloatAsState(
        targetValue = completedSteps / 3f,
        animationSpec = tween(durationMillis = 350),
        label = "setup_progress"
    )

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFF6B2C),
                modifier = Modifier.size(48.dp)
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
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "SBoard",
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.secondaryKey,
                    border = BorderStroke(1.dp, colors.chipBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "100% Offline • Zero Internet",
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Animated 3-step progress bar
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Onboarding",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (completedSteps == 3) {
                        "All Set — Ready to Scan!"
                    } else {
                        "$completedSteps of 3 steps completed"
                    },
                    color = if (completedSteps == 3) colors.accent else colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = colors.accent,
                trackColor = colors.chipBorder,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
        }

        // Step 1: Enable SBoard
        SetupStepCard(
            stepNumber = "1",
            title = "Enable SBoard",
            subtitle = if (isImeEnabled) {
                "Enabled in Android Input Methods"
            } else {
                "Turn on SBoard in system keyboard settings"
            },
            actionLabel = "Enable",
            isCompleted = isImeEnabled,
            onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        )

        // Step 2: Select SBoard
        SetupStepCard(
            stepNumber = "2",
            title = "Select SBoard",
            subtitle = if (isImeSelected) {
                "Active system keyboard"
            } else {
                "Choose SBoard from the keyboard picker"
            },
            actionLabel = "Select",
            isCompleted = isImeSelected,
            onClick = {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            }
        )

        // Step 3: Camera Permission
        SetupStepCard(
            stepNumber = "3",
            title = "Camera Permission",
            subtitle = if (hasCameraPermission) {
                "Offline CameraX + ML Kit scanner ready"
            } else {
                "Needed for inline QR & barcode scanning"
            },
            actionLabel = "Allow",
            isCompleted = hasCameraPermission,
            onClick = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Test Keyboard & Scanner",
            color = colors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )

        OutlinedTextField(
            value = testInput,
            onValueChange = { testInput = it },
            placeholder = {
                Text(
                    text = "Tap here to test SBoard...",
                    color = colors.textSecondary
                )
            },
            singleLine = false,
            minLines = 2,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.chipBorder,
                focusedContainerColor = colors.keySurface,
                unfocusedContainerColor = colors.keySurface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SetupStepCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    actionLabel: String,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    val colors = SBoardTheme.colors

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.keySurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) colors.chipBorder else colors.accent
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (isCompleted) 11.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Completed",
                    tint = colors.accent,
                    modifier = Modifier.size(26.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(colors.secondaryKey)
                        .border(1.dp, colors.chipBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stepNumber,
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }

            if (!isCompleted) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.accent
                ) {
                    Text(
                        text = actionLabel,
                        color = colors.onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    themeConfig: SBoardThemeConfig,
    themePreferences: ThemePreferences,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val versionName = remember(context) { resolveAppVersionName(context) }
    var hasScreenshotPermission by remember {
        mutableStateOf(RecentScreenshotHelper.hasMediaPermission(context))
    }

    val screenshotPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it } || RecentScreenshotHelper.hasMediaPermission(context)
        hasScreenshotPermission = granted
        themePreferences.setEnableRecentScreenshot(granted)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasScreenshotPermission = RecentScreenshotHelper.hasMediaPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text(
                text = "Appearance & Behavior",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Theme changes update the live SBoard keyboard instantly.",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }

        // Keyboard Base Theme selector
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Keyboard Base Theme",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KeyboardBaseTheme.entries.forEach { baseTheme ->
                    BaseThemePreviewCard(
                        baseTheme = baseTheme,
                        accentColor = themeConfig.accentColor.color,
                        isSelected = themeConfig.baseTheme == baseTheme,
                        onClick = { themePreferences.setBaseTheme(baseTheme) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Accent Color selector + mini live preview
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Accent Color",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.keySurface,
                border = BorderStroke(1.dp, colors.chipBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccentColorPreset.entries.forEach { preset ->
                            val selected = themeConfig.accentColor == preset
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(preset.color)
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { themePreferences.setAccentColor(preset) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "${preset.label} selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Live mini-preview bar showing Scan pill and Enter key on active base theme
                    MiniThemePreviewBar(themeConfig = themeConfig)
                }
            }
        }

        // Feedback section
        SettingsSectionCard(title = "Feedback") {
            SettingSwitchRow(
                title = "Beep on scan",
                subtitle = "Play a crisp beep when a QR or barcode is scanned",
                checked = themeConfig.beepOnScan,
                onCheckedChange = { themePreferences.setBeepOnScan(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Vibrate on scan",
                subtitle = "Short haptic pulse on successful barcode detection",
                checked = themeConfig.vibrateOnScan,
                onCheckedChange = { themePreferences.setVibrateOnScan(it) }
            )
        }

        // Typing section
        SettingsSectionCard(title = "Typing") {
            SettingSwitchRow(
                title = "Vibrate on keypress",
                subtitle = "Subtle haptic feedback when tapping keys",
                checked = themeConfig.vibrateOnKeypress,
                onCheckedChange = { themePreferences.setVibrateOnKeypress(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Sound on keypress",
                subtitle = "Play system keypress sounds while typing",
                checked = themeConfig.soundOnKeypress,
                onCheckedChange = { themePreferences.setSoundOnKeypress(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Auto-capitalise sentences",
                subtitle = "Capitalise the first letter at the start of sentences",
                checked = themeConfig.autoCapitalizeSentences,
                onCheckedChange = { themePreferences.setAutoCapitalizeSentences(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Word suggestions",
                subtitle = "Suggest English & learned words offline",
                checked = themeConfig.enableWordSuggestions,
                onCheckedChange = { themePreferences.setEnableWordSuggestions(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Pop-up on keypress",
                subtitle = "Show floating key preview bubble when tapping keys",
                checked = themeConfig.enableKeyPreviewPopup,
                onCheckedChange = { themePreferences.setEnableKeyPreviewPopup(it) }
            )
        }

        // Features section (feature flags dynamically show/hide IME features)
        SettingsSectionCard(title = "Features") {
            SettingSwitchRow(
                title = "Emoji picker",
                subtitle = "Offline categorized emoji grid & recent emojis",
                checked = themeConfig.enableEmojiPicker,
                onCheckedChange = { themePreferences.setEnableEmojiPicker(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Smart UPI & Wi-Fi QR parser",
                subtitle = "Extract UPI IDs, names, and Wi-Fi passwords into quick chips",
                checked = themeConfig.enableSmartQrParser,
                onCheckedChange = { themePreferences.setEnableSmartQrParser(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Clipboard & pinned snippets",
                subtitle = "Save copied text offline with pin support",
                checked = themeConfig.enableClipboard,
                onCheckedChange = { themePreferences.setEnableClipboard(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Text-to-QR generator",
                subtitle = "Turn selected, typed, or copied text into a QR code",
                checked = themeConfig.enableReverseQr,
                onCheckedChange = { themePreferences.setEnableReverseQr(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Double-space for period",
                subtitle = "Double-tap Space after a word to insert \". \"",
                checked = themeConfig.enableDoubleSpacePeriod,
                onCheckedChange = { themePreferences.setEnableDoubleSpacePeriod(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            SettingSwitchRow(
                title = "Recent screenshot chip",
                subtitle = if (themeConfig.enableRecentScreenshot && !hasScreenshotPermission) {
                    "Allow Photos/Media access to detect recent screenshots"
                } else {
                    "Show 1-tap paste pill in Row 2 when a recent screenshot is taken"
                },
                checked = themeConfig.enableRecentScreenshot,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        themePreferences.setEnableRecentScreenshot(false)
                    } else if (RecentScreenshotHelper.hasMediaPermission(context)) {
                        hasScreenshotPermission = true
                        themePreferences.setEnableRecentScreenshot(true)
                    } else {
                        screenshotPermissionLauncher.launch(
                            RecentScreenshotHelper.requiredMediaPermissions()
                        )
                    }
                }
            )
        }

        // Scanner section
        SettingsSectionCard(title = "Scanner") {
            SettingSwitchRow(
                title = "Default Scan Mode: ${if (themeConfig.defaultManualScan) "Manual" else "Auto"}",
                subtitle = if (themeConfig.defaultManualScan) {
                    "Aim crosshair and tap Capture to commit"
                } else {
                    "Auto-commit center barcode immediately"
                },
                checked = themeConfig.defaultManualScan,
                onCheckedChange = { themePreferences.setDefaultManualScan(it) }
            )
            HorizontalDivider(color = colors.chipBorder)
            ScanSuffixSelectorRow(
                selectedSuffix = themeConfig.scanSuffix,
                onSelectSuffix = { themePreferences.setScanSuffix(it) }
            )
        }

        // Bring-Your-Own-Free-API-Key AI assistant section
        AiAssistantSettingsSection(
            themeConfig = themeConfig,
            themePreferences = themePreferences
        )

        // About section
        SettingsSectionCard(title = "ABOUT") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAbout)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "About SBoard",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Version $versionName • Open source & privacy-first",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open About SBoard",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AiAssistantSettingsSection(
    themeConfig: SBoardThemeConfig,
    themePreferences: ThemePreferences
) {
    val colors = SBoardTheme.colors
    val scope = rememberCoroutineScope()
    var showApiKey by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.chipBorder,
        focusedContainerColor = colors.secondaryKey,
        unfocusedContainerColor = colors.secondaryKey,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.textSecondary,
        cursorColor = colors.accent
    )

    SettingsSectionCard(title = "AI Assistant (Free API)") {
        SettingSwitchRow(
            title = "Enable AI Assistant",
            subtitle = "Show ✨ AI rewrite button on keyboard. Network is used only when you tap Rewrite.",
            checked = themeConfig.enableAiAssistant,
            onCheckedChange = { themePreferences.setEnableAiAssistant(it) }
        )

        if (themeConfig.enableAiAssistant) {
            HorizontalDivider(color = colors.chipBorder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Provider",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiProvider.entries.forEach { provider ->
                        val selected = themeConfig.aiProvider == provider
                        Surface(
                            onClick = {
                                themePreferences.setAiProvider(provider)
                                testResult = null
                            },
                            shape = RoundedCornerShape(50),
                            color = if (selected) colors.accent else colors.secondaryKey,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) colors.accent else colors.chipBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = provider.displayName,
                                    color = if (selected) colors.onAccent else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = themeConfig.aiApiKey,
                    onValueChange = {
                        themePreferences.setAiApiKey(it)
                        testResult = null
                    },
                    label = { Text("API Key", fontSize = 12.sp) },
                    placeholder = {
                        Text(
                            text = if (themeConfig.aiProvider == AiProvider.GEMINI) "AIza..." else "sk-or-...",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                                tint = colors.textSecondary
                            )
                        }
                    },
                    colors = textFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = themeConfig.aiModel,
                    onValueChange = {
                        themePreferences.setAiModel(it)
                        testResult = null
                    },
                    label = { Text("Model ID", fontSize = 12.sp) },
                    placeholder = {
                        Text(
                            text = themeConfig.aiProvider.defaultModel,
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    colors = textFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (isTesting) return@Button
                            isTesting = true
                            testResult = null
                            scope.launch {
                                val result = AiRewriteClient.testConnection(
                                    AiConfig(
                                        provider = themeConfig.aiProvider,
                                        apiKey = themeConfig.aiApiKey,
                                        model = themeConfig.aiModel.ifBlank {
                                            themeConfig.aiProvider.defaultModel
                                        }
                                    )
                                )
                                isTesting = false
                                testResult = result.fold(
                                    onSuccess = { msg -> true to msg },
                                    onFailure = { err ->
                                        false to (err.message ?: "Connection failed.")
                                    }
                                )
                            }
                        },
                        enabled = !isTesting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent,
                            disabledContainerColor = colors.secondaryKey,
                            disabledContentColor = colors.textSecondary
                        )
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Testing...",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = "Test Connection",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                testResult?.let { (isSuccess, message) ->
                    Text(
                        text = message,
                        color = if (isSuccess) Color(0xFF10B981) else Color(0xFFEF4444),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanSuffixSelectorRow(
    selectedSuffix: ScanSuffix,
    onSelectSuffix: (ScanSuffix) -> Unit
) {
    val colors = SBoardTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column {
            Text(
                text = "Batch Scan Suffix",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Appended automatically after each scan in Batch mode",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ScanSuffix.entries.forEach { suffix ->
                val selected = selectedSuffix == suffix
                Surface(
                    onClick = { onSelectSuffix(suffix) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) colors.accent else colors.secondaryKey,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) colors.accent else colors.chipBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = suffix.label,
                            color = if (selected) colors.onAccent else colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = SBoardTheme.colors

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = colors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.keySurface,
            border = BorderStroke(1.dp, colors.chipBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun BaseThemePreviewCard(
    baseTheme: KeyboardBaseTheme,
    accentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.keySurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.accent else colors.chipBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Miniature keyboard surface preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(baseTheme.background)
                    .border(1.dp, baseTheme.border, RoundedCornerShape(8.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(baseTheme.keycap)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(baseTheme.secondaryKey)
                    )
                    Box(
                        modifier = Modifier
                            .weight(2.2f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(baseTheme.keycap)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accentColor)
                    )
                }
            }

            Text(
                text = baseTheme.label,
                color = if (isSelected) colors.accent else colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MiniThemePreviewBar(themeConfig: SBoardThemeConfig) {
    val base = themeConfig.baseTheme
    val accent = themeConfig.accentColor.color

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(base.background)
            .border(1.dp, base.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Mini Scan pill
        Surface(
            shape = RoundedCornerShape(50),
            color = accent
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Scan",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Mini SBoard Spacebar
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = base.keycap,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .height(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "SBoard",
                    color = base.secondaryText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Mini Enter key
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent,
            modifier = Modifier
                .width(40.dp)
                .height(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = SBoardTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.secondaryKey,
                uncheckedBorderColor = colors.chipBorder
            )
        )
    }
}

private fun checkImeEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        ?: return false
    return imm.enabledInputMethodList.any { it.packageName == context.packageName }
}

private fun checkImeSelected(context: Context): Boolean {
    val currentIme = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    ) ?: return false
    return currentIme.startsWith(context.packageName)
}

private fun checkCameraPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
}
