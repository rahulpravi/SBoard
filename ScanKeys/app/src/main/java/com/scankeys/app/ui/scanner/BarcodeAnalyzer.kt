package com.scankeys.app.ui.scanner

import android.annotation.SuppressLint
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlin.math.abs
import kotlin.math.hypot

/**
 * CameraX ImageAnalysis.Analyzer backed by the bundled offline ML Kit Barcode Scanner.
 * Filters detections to the central target zone and prioritizes the barcode closest to
 * the center crosshair. Supports both Auto Mode (debounced auto-commit) and Manual Mode
 * (live target preview without auto-commit).
 */
class BarcodeAnalyzer(
    private val onAutoBarcodeDetected: (rawValue: String, formatLabel: String) -> Unit,
    private val onManualTargetChanged: (rawValue: String?, formatLabel: String?) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
    )

    @Volatile
    private var isManualMode: Boolean = false

    @Volatile
    private var lastAutoScannedValue: String? = null

    @Volatile
    private var lastAutoScannedAtMs: Long = 0L

    @Volatile
    private var lastManualCode: String? = null

    @Volatile
    private var lastManualFormat: String? = null

    @Volatile
    private var lastManualSeenAtMs: Long = 0L

    fun setManualMode(enabled: Boolean) {
        if (isManualMode != enabled) {
            isManualMode = enabled
            lastManualCode = null
            lastManualFormat = null
            lastManualSeenAtMs = 0L
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val isRotated = rotationDegrees == 90 || rotationDegrees == 270
        // ML Kit returns boundingBox coordinates in the upright (post-rotation) space
        val uprightWidth = if (isRotated) imageProxy.height.toFloat() else imageProxy.width.toFloat()
        val uprightHeight = if (isRotated) imageProxy.width.toFloat() else imageProxy.height.toFloat()

        val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)

        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val target = findCenterMostBarcode(barcodes, uprightWidth, uprightHeight)
                val now = SystemClock.elapsedRealtime()

                if (isManualMode) {
                    handleManualFrame(target, now)
                } else {
                    handleAutoFrame(target, now)
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun handleAutoFrame(target: Barcode?, nowMs: Long) {
        val rawValue = target?.rawValue?.takeIf { it.isNotBlank() } ?: return
        if (rawValue == lastAutoScannedValue && (nowMs - lastAutoScannedAtMs) < AUTO_DEBOUNCE_MS) {
            return
        }

        lastAutoScannedValue = rawValue
        lastAutoScannedAtMs = nowMs
        onAutoBarcodeDetected(rawValue, formatLabel(target.format))
    }

    private fun handleManualFrame(target: Barcode?, nowMs: Long) {
        val rawValue = target?.rawValue?.takeIf { it.isNotBlank() }
        if (rawValue != null && target != null) {
            val format = formatLabel(target.format)
            lastManualSeenAtMs = nowMs
            if (rawValue != lastManualCode || format != lastManualFormat) {
                lastManualCode = rawValue
                lastManualFormat = format
                onManualTargetChanged(rawValue, format)
            }
        } else if (lastManualCode != null && (nowMs - lastManualSeenAtMs) >= MANUAL_CLEAR_MS) {
            lastManualCode = null
            lastManualFormat = null
            onManualTargetChanged(null, null)
        }
    }

    /**
     * Restricts candidates to the central viewfinder zone and picks the barcode
     * whose bounding box center is closest to the image center crosshair.
     */
    private fun findCenterMostBarcode(
        barcodes: List<Barcode>,
        uprightWidth: Float,
        uprightHeight: Float
    ): Barcode? {
        if (barcodes.isEmpty() || uprightWidth <= 0f || uprightHeight <= 0f) return null

        val centerX = uprightWidth / 2f
        val centerY = uprightHeight / 2f
        val targetHalfW = uprightWidth * 0.36f
        val targetHalfH = if (uprightHeight > uprightWidth) {
            // Portrait sensor feed is cropped vertically inside the wide keyboard viewfinder
            uprightHeight * 0.28f
        } else {
            uprightHeight * 0.38f
        }

        return barcodes
            .asSequence()
            .filter { !it.rawValue.isNullOrBlank() }
            .mapNotNull { barcode ->
                val box = barcode.boundingBox ?: return@mapNotNull null
                val dx = box.centerX() - centerX
                val dy = box.centerY() - centerY
                val inTargetZone = (abs(dx) <= targetHalfW && abs(dy) <= targetHalfH) ||
                    box.contains(centerX.toInt(), centerY.toInt())
                if (!inTargetZone) return@mapNotNull null
                barcode to hypot(dx, dy)
            }
            .minByOrNull { it.second }
            ?.first
    }

    fun close() {
        scanner.close()
    }

    private fun formatLabel(format: Int): String {
        return when (format) {
            Barcode.FORMAT_QR_CODE -> "QR"
            Barcode.FORMAT_EAN_13 -> "EAN-13"
            Barcode.FORMAT_EAN_8 -> "EAN-8"
            Barcode.FORMAT_UPC_A -> "UPC-A"
            Barcode.FORMAT_UPC_E -> "UPC-E"
            Barcode.FORMAT_CODE_128 -> "CODE-128"
            Barcode.FORMAT_CODE_39 -> "CODE-39"
            Barcode.FORMAT_CODE_93 -> "CODE-93"
            Barcode.FORMAT_DATA_MATRIX -> "DATA MATRIX"
            Barcode.FORMAT_PDF417 -> "PDF417"
            Barcode.FORMAT_AZTEC -> "AZTEC"
            Barcode.FORMAT_ITF -> "ITF"
            Barcode.FORMAT_CODABAR -> "CODABAR"
            else -> "BARCODE"
        }
    }

    private companion object {
        const val AUTO_DEBOUNCE_MS = 1400L
        const val MANUAL_CLEAR_MS = 800L
    }
}
