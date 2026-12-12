package com.scankeys.app

import android.Manifest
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.scankeys.app.ui.theme.ScanKeysColors
import com.scankeys.app.ui.theme.ScanKeysTheme

/**
 * Onboarding and Settings screen with 3 setup status cards:
 * 1. Enable ScanKeys in System Settings
 * 2. Select ScanKeys as active keyboard
 * 3. Grant Camera Permission
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScanKeysTheme {
                OnboardingScreen()
            }
        }
    }
}

@Composable
private fun OnboardingScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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

    Surface(
        color = ScanKeysColors.Background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ScanKeysColors.AccentOrange,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = ScanKeysColors.TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "SBoard",
                        color = ScanKeysColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "100% Offline Barcode & QR Keyboard",
                        color = ScanKeysColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            SetupStatusCard(
                stepNumber = "1",
                title = "Enable SBoard Keyboard",
                subtitle = if (isImeEnabled) {
                    "Enabled in Android Input Methods"
                } else {
                    "Tap to open System Settings and enable SBoard"
                },
                icon = Icons.Rounded.Settings,
                isCompleted = isImeEnabled,
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            )

            SetupStatusCard(
                stepNumber = "2",
                title = "Select SBoard as Active Keyboard",
                subtitle = if (isImeSelected) {
                    "SBoard is your active keyboard"
                } else {
                    "Tap to choose SBoard from the keyboard picker"
                },
                icon = Icons.Rounded.Keyboard,
                isCompleted = isImeSelected,
                onClick = {
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.showInputMethodPicker()
                }
            )

            SetupStatusCard(
                stepNumber = "3",
                title = "Grant Camera Permission",
                subtitle = if (hasCameraPermission) {
                    "Offline scanner ready (no internet permission used)"
                } else {
                    "Required for inline CameraX + ML Kit scanning"
                },
                icon = Icons.Rounded.CameraAlt,
                isCompleted = hasCameraPermission,
                onClick = {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Test Keyboard & Scanner",
                color = ScanKeysColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            OutlinedTextField(
                value = testInput,
                onValueChange = { testInput = it },
                placeholder = {
                    Text(
                        text = "Tap here to test SBoard...",
                        color = ScanKeysColors.TextSecondary
                    )
                },
                singleLine = false,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ScanKeysColors.TextPrimary,
                    unfocusedTextColor = ScanKeysColors.TextPrimary,
                    focusedBorderColor = ScanKeysColors.AccentOrange,
                    unfocusedBorderColor = ScanKeysColors.ChipBorder,
                    focusedContainerColor = ScanKeysColors.KeySurface,
                    unfocusedContainerColor = ScanKeysColors.KeySurface
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SetupStatusCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = ScanKeysColors.KeySurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) ScanKeysColors.ChipBorder else ScanKeysColors.AccentOrange
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (isCompleted) ScanKeysColors.AccentOrange else ScanKeysColors.TextPrimary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$stepNumber. $title",
                    color = ScanKeysColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = ScanKeysColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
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
