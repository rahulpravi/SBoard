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

/**
 * CameraX ImageAnalysis.Analyzer backed by the bundled offline ML Kit Barcode Scanner.
 * Includes a cooldown debounce so continuous batch scanning does not duplicate frames.
 */
class BarcodeAnalyzer(
    private val onBarcodeDetected: (rawValue: String, formatLabel: String) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
    )

    @Volatile
    private var lastScannedValue: String? = null

    @Volatile
    private var lastScannedAtMs: Long = 0L

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val inputImage = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.imageInfo.rotationDegrees
        )

        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val detected = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return@addOnSuccessListener
                val rawValue = detected.rawValue ?: return@addOnSuccessListener
                val now = SystemClock.elapsedRealtime()

                // Debounce identical codes for 1400ms to prevent duplicate commits in Batch Mode
                if (rawValue == lastScannedValue && (now - lastScannedAtMs) < DEBOUNCE_WINDOW_MS) {
                    return@addOnSuccessListener
                }

                lastScannedValue = rawValue
                lastScannedAtMs = now
                onBarcodeDetected(rawValue, formatLabel(detected.format))
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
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
        const val DEBOUNCE_WINDOW_MS = 1400L
    }
}
