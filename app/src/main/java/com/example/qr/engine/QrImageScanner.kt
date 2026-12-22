package com.example.qr.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.example.qr.model.QrBarcodeFormat
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class DetectedBarcode(
    val rawValue: String,
    val displayValue: String,
    val format: QrBarcodeFormat
)

sealed interface GalleryScanOutcome {
    data class Success(val codes: List<DetectedBarcode>) : GalleryScanOutcome
    data object NoCodeFound : GalleryScanOutcome
    data class Error(val message: String) : GalleryScanOutcome
}

@Singleton
class QrImageScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scanner: BarcodeScanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_PDF417,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_AZTEC
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    @OptIn(ExperimentalGetImage::class)
    fun analyzeCameraFrame(
        imageProxy: ImageProxy,
        onDetected: (List<DetectedBarcode>) -> Unit,
        onComplete: () -> Unit
    ) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            onComplete()
            return
        }

        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val detected = mapBarcodes(barcodes)
                if (detected.isNotEmpty()) {
                    onDetected(detected)
                }
            }
            .addOnFailureListener {
                // Ignore transient frame decode failures gracefully
            }
            .addOnCompleteListener {
                imageProxy.close()
                onComplete()
            }
    }

    suspend fun scanGalleryUri(uri: Uri): GalleryScanOutcome = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(uri, maxLongEdge = 2048)
                ?: return@withContext GalleryScanOutcome.Error("Unable to read the selected image")
            try {
                val inputImage = InputImage.fromBitmap(bitmap, 0)
                val barcodes = scanner.process(inputImage).awaitResult()
                val mapped = mapBarcodes(barcodes)
                if (mapped.isEmpty()) {
                    GalleryScanOutcome.NoCodeFound
                } else {
                    GalleryScanOutcome.Success(mapped)
                }
            } finally {
                bitmap.recycle()
            }
        }.getOrElse { err ->
            GalleryScanOutcome.Error(err.localizedMessage ?: "Failed to scan selected image")
        }
    }

    private fun mapBarcodes(barcodes: List<Barcode>): List<DetectedBarcode> {
        return barcodes.mapNotNull { barcode ->
            val raw = barcode.rawValue?.takeIf { it.isNotBlank() }
                ?: barcode.displayValue?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val display = barcode.displayValue?.takeIf { it.isNotBlank() } ?: raw
            val format = QrBarcodeFormat.fromMlKit(barcode.format) ?: return@mapNotNull null
            DetectedBarcode(
                rawValue = raw,
                displayValue = display,
                format = format
            )
        }
    }

    private fun decodeScaledBitmap(uri: Uri, maxLongEdge: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sample = 1
        while ((rawW / sample) > maxLongEdge || (rawH / sample) > maxLongEdge) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val rotated = applyExifOrientation(decoded, orientation)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
