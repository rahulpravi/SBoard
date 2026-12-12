package com.scankeys.app.ui.scanner

import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.scankeys.app.ui.theme.ScanKeysColors
import java.util.concurrent.Executors

/**
 * Inline CameraX + ML Kit barcode/QR scanner that replaces the key grid area
 * without leaving the current app. Supports Auto Mode and Manual Capture Mode.
 */
@Composable
fun InlineScannerPanel(
    lifecycleOwner: LifecycleOwner,
    hasCameraPermission: Boolean,
    autoEnterEnabled: Boolean,
    flashlightEnabled: Boolean,
    isManualScanMode: Boolean,
    pendingManualCode: String?,
    onClose: () -> Unit,
    onToggleAutoEnter: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleManualScanMode: () -> Unit,
    onManualCapture: () -> Unit,
    onRequestPermission: () -> Unit,
    onAutoBarcodeDetected: (rawValue: String, formatLabel: String) -> Unit,
    onManualTargetChanged: (rawValue: String?, formatLabel: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!hasCameraPermission) {
        MissingCameraPermissionView(
            onRequestPermission = onRequestPermission,
            onClose = onClose,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val currentOnAutoDetected by rememberUpdatedState(onAutoBarcodeDetected)
    val currentOnManualTargetChanged by rememberUpdatedState(onManualTargetChanged)
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val analyzer = remember {
        BarcodeAnalyzer(
            onAutoBarcodeDetected = { rawValue, formatLabel ->
                ContextCompat.getMainExecutor(context).execute {
                    currentOnAutoDetected(rawValue, formatLabel)
                }
            },
            onManualTargetChanged = { rawValue, formatLabel ->
                ContextCompat.getMainExecutor(context).execute {
                    currentOnManualTargetChanged(rawValue, formatLabel)
                }
            }
        )
    }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(analyzer, isManualScanMode) {
        analyzer.setManualMode(isManualScanMode)
    }

    LaunchedEffect(boundCamera, flashlightEnabled) {
        val camera = boundCamera ?: return@LaunchedEffect
        if (camera.cameraInfo.hasFlashUnit()) {
            camera.cameraControl.enableTorch(flashlightEnabled)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        val listener = Runnable {
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val resolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(1280, 720),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()

            val imageAnalysis = ImageAnalysis.Builder()
                .setResolutionSelector(resolutionSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(analyzerExecutor, analyzer)
                }

            try {
                cameraProvider.unbindAll()
                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (_: Exception) {
                // Camera binding may fail if hardware is temporarily unavailable
            }
        }

        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            boundCamera?.cameraControl?.enableTorch(false)
            boundCamera = null
            runCatching { cameraProviderFuture.get().unbindAll() }
            analyzer.close()
            analyzerExecutor.shutdown()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScanKeysColors.Background)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        // Scanner controls top bar: Close, Auto/Manual toggle, Auto-Enter toggle, Flashlight
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onClose,
                shape = RoundedCornerShape(50),
                color = ScanKeysColors.AccentOrange,
                modifier = Modifier.height(30.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close scanner",
                        tint = ScanKeysColors.TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Close",
                        color = ScanKeysColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Compact Auto / Manual mode pill toggle
                Surface(
                    onClick = onToggleManualScanMode,
                    shape = RoundedCornerShape(50),
                    color = if (isManualScanMode) ScanKeysColors.KeyPressed else ScanKeysColors.KeySurface,
                    border = BorderStroke(
                        1.dp,
                        if (isManualScanMode) ScanKeysColors.AccentOrange else ScanKeysColors.ChipBorder
                    ),
                    modifier = Modifier.height(30.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isManualScanMode) "Manual" else "Auto",
                            color = if (isManualScanMode) {
                                ScanKeysColors.TextPrimary
                            } else {
                                ScanKeysColors.TextSecondary
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Auto-Enter (Batch Mode) toggle
                Surface(
                    onClick = onToggleAutoEnter,
                    shape = RoundedCornerShape(50),
                    color = if (autoEnterEnabled) ScanKeysColors.KeyPressed else ScanKeysColors.KeySurface,
                    border = BorderStroke(
                        1.dp,
                        if (autoEnterEnabled) ScanKeysColors.AccentOrange else ScanKeysColors.ChipBorder
                    ),
                    modifier = Modifier.height(30.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (autoEnterEnabled) "Auto-Enter: ON" else "Auto-Enter",
                            color = if (autoEnterEnabled) {
                                ScanKeysColors.TextPrimary
                            } else {
                                ScanKeysColors.TextSecondary
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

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
                        tint = if (flashlightEnabled) {
                            ScanKeysColors.AccentOrange
                        } else {
                            ScanKeysColors.TextSecondary
                        },
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // CameraX PreviewView with center crosshair reticle & optional Manual Capture bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            ScannerFrameOverlay(
                isTargetLocked = isManualScanMode && !pendingManualCode.isNullOrBlank(),
                modifier = Modifier.fillMaxSize()
            )

            if (isManualScanMode) {
                ManualCaptureBar(
                    pendingCode = pendingManualCode,
                    onCaptureClick = onManualCapture,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ManualCaptureBar(
    pendingCode: String?,
    onCaptureClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasTarget = !pendingCode.isNullOrBlank()

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = ScanKeysColors.Background.copy(alpha = 0.90f),
            border = BorderStroke(
                width = 1.dp,
                color = if (hasTarget) ScanKeysColors.AccentOrange else ScanKeysColors.ChipBorder
            ),
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = pendingCode ?: "Aim at a code...",
                    color = if (hasTarget) ScanKeysColors.TextPrimary else ScanKeysColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (hasTarget) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            onClick = onCaptureClick,
            enabled = hasTarget,
            shape = RoundedCornerShape(50),
            color = if (hasTarget) ScanKeysColors.AccentOrange else ScanKeysColors.KeySurface,
            modifier = Modifier.height(36.dp)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Capture",
                    color = if (hasTarget) ScanKeysColors.TextPrimary else ScanKeysColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ScannerFrameOverlay(
    isTargetLocked: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val frameWidth = size.width * 0.64f
        val frameHeight = size.height * 0.56f
        val left = (size.width - frameWidth) / 2f
        val top = (size.height - frameHeight) / 2f
        val right = left + frameWidth
        val bottom = top + frameHeight
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val cornerLength = 20.dp.toPx()
        val strokeWidth = 3.dp.toPx()

        // Subtle outer border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(frameWidth, frameHeight),
            cornerRadius = CornerRadius(12.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        val accent = Color(0xFFFF5722)

        // Top-left corner
        drawLine(accent, Offset(left, top + cornerLength), Offset(left, top), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left, top), Offset(left + cornerLength, top), strokeWidth, StrokeCap.Round)

        // Top-right corner
        drawLine(accent, Offset(right - cornerLength, top), Offset(right, top), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(right, top), Offset(right, top + cornerLength), strokeWidth, StrokeCap.Round)

        // Bottom-left corner
        drawLine(accent, Offset(left, bottom - cornerLength), Offset(left, bottom), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left, bottom), Offset(left + cornerLength, bottom), strokeWidth, StrokeCap.Round)

        // Bottom-right corner
        drawLine(accent, Offset(right - cornerLength, bottom), Offset(right, bottom), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(right, bottom - cornerLength), Offset(right, bottom), strokeWidth, StrokeCap.Round)

        // Center targeting crosshair reticle
        val reticleColor = if (isTargetLocked) accent else Color.White.copy(alpha = 0.85f)
        val reticleArm = 10.dp.toPx()
        val reticleGap = 4.dp.toPx()
        val reticleStroke = 2.dp.toPx()

        drawLine(
            reticleColor,
            Offset(centerX - reticleArm - reticleGap, centerY),
            Offset(centerX - reticleGap, centerY),
            reticleStroke,
            StrokeCap.Round
        )
        drawLine(
            reticleColor,
            Offset(centerX + reticleGap, centerY),
            Offset(centerX + reticleArm + reticleGap, centerY),
            reticleStroke,
            StrokeCap.Round
        )
        drawLine(
            reticleColor,
            Offset(centerX, centerY - reticleArm - reticleGap),
            Offset(centerX, centerY - reticleGap),
            reticleStroke,
            StrokeCap.Round
        )
        drawLine(
            reticleColor,
            Offset(centerX, centerY + reticleGap),
            Offset(centerX, centerY + reticleArm + reticleGap),
            reticleStroke,
            StrokeCap.Round
        )
        drawCircle(
            color = reticleColor,
            radius = 2.dp.toPx(),
            center = Offset(centerX, centerY)
        )
    }
}

@Composable
private fun MissingCameraPermissionView(
    onRequestPermission: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScanKeysColors.Background)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Camera permission is required for offline barcode & QR scanning.",
            color = ScanKeysColors.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = ScanKeysColors.KeySurface)
            ) {
                Text("Back", color = ScanKeysColors.TextPrimary)
            }
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = ScanKeysColors.AccentOrange)
            ) {
                Text("Grant Permission", color = ScanKeysColors.TextPrimary)
            }
        }
    }
}
