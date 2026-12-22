package com.example.qr.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.qr.model.QrBarcodeFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class SavedQrImageResult(
    val uri: Uri,
    val displayName: String
)

@Singleton
class QrStorageHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val shareCacheDir: File
        get() = File(context.cacheDir, "faza_qr_share").apply { mkdirs() }

    suspend fun saveCodeToGallery(
        bitmap: Bitmap,
        format: QrBarcodeFormat
    ): SavedQrImageResult = withContext(Dispatchers.IO) {
        val safeTag = format.name
        val displayName = "FAZA_QR_${safeTag}_${System.currentTimeMillis()}.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FAZA QR")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create gallery entry")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Unable to open gallery output stream")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
            SavedQrImageResult(uri = uri, displayName = displayName)
        } else {
            val appPictures = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val outDir = File(appPictures, "FAZA QR").apply { mkdirs() }
            val outFile = File(outDir, displayName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            SavedQrImageResult(uri = uri, displayName = displayName)
        }
    }

    suspend fun createShareImageUri(
        bitmap: Bitmap,
        format: QrBarcodeFormat
    ): Uri = withContext(Dispatchers.IO) {
        val fileName = "FAZA_QR_${format.name}_${System.currentTimeMillis()}.png"
        val shareFile = File(shareCacheDir, fileName)
        FileOutputStream(shareFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
    }
}
