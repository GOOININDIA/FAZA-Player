package com.example.qr.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.qr.model.QrBarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QrCodeGenerator @Inject constructor() {

    suspend fun generateBitmap(
        content: String,
        format: QrBarcodeFormat,
        foregroundArgb: Int,
        backgroundArgb: Int
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            val isLinear = !format.is2D
            val targetWidth = if (isLinear) 1000 else 840
            val matrixHeight = if (isLinear) 320 else 840
            val hints = buildMap<EncodeHintType, Any> {
                put(EncodeHintType.MARGIN, 2)
                if (format == QrBarcodeFormat.QR_CODE || format == QrBarcodeFormat.PDF417 || format == QrBarcodeFormat.AZTEC) {
                    put(EncodeHintType.CHARACTER_SET, "UTF-8")
                }
                if (format == QrBarcodeFormat.QR_CODE) {
                    put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M)
                }
            }

            val bitMatrix = MultiFormatWriter().encode(
                content,
                format.zxingFormat,
                targetWidth,
                matrixHeight,
                hints
            )

            val w = bitMatrix.width
            val h = bitMatrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (bitMatrix[x, y]) foregroundArgb else backgroundArgb
                }
            }

            val rawBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            rawBitmap.setPixels(pixels, 0, w, 0, 0, w, h)

            if (!isLinear) {
                rawBitmap
            } else {
                // Append crisp human-readable label below 1D barcode
                val footerHeight = 96
                val labeled = Bitmap.createBitmap(w, h + footerHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(labeled)
                canvas.drawColor(backgroundArgb)
                canvas.drawBitmap(rawBitmap, 0f, 0f, null)
                rawBitmap.recycle()

                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = foregroundArgb
                    textSize = 42f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.MONOSPACE
                }
                val baseline = h + (footerHeight * 0.62f)
                canvas.drawText(content.take(40), w / 2f, baseline, textPaint)
                labeled
            }
        }
    }
}
