package com.example.editz.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.editz.engine.AdjustmentMath
import com.example.editz.model.ExportFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class ImportedImageResult(
    val localPath: String,
    val width: Int,
    val height: Int
)

data class SavedGalleryResult(
    val uri: Uri,
    val displayName: String,
    val byteSize: Long
)

@Singleton
class EditzFileStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val projectsRootDir: File
        get() = File(context.filesDir, "faza_editz/projects").apply { mkdirs() }

    private val shareCacheDir: File
        get() = File(context.cacheDir, "faza_editz_share").apply { mkdirs() }

    /**
     * Copies a picked gallery image into app-internal storage so it survives Photo Picker URI expiry
     * and app restarts, normalizing EXIF orientation and capping overly huge imports at 4096px.
     */
    suspend fun importPickedImage(uri: Uri, projectId: String): ImportedImageResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth.coerceAtLeast(1)
        val rawH = boundsOpts.outHeight.coerceAtLeast(1)

        var sampleSize = 1
        val maxImportEdge = 4096
        while ((rawW / sampleSize) > maxImportEdge || (rawH / sampleSize) > maxImportEdge) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Unable to decode selected photo")

        val exifOrientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = applyExifOrientation(decoded, exifOrientation)
        if (oriented !== decoded) {
            decoded.recycle()
        }

        val (targetW, targetH) = AdjustmentMath.computeDownscaledSize(
            oriented.width,
            oriented.height,
            maxImportEdge
        )
        val finalBitmap = if (targetW != oriented.width || targetH != oriented.height) {
            Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }

        val projectDir = File(projectsRootDir, projectId).apply { mkdirs() }
        val fileName = "img_${UUID.randomUUID()}.png"
        val destFile = File(projectDir, fileName)
        FileOutputStream(destFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val resultW = finalBitmap.width
        val resultH = finalBitmap.height
        finalBitmap.recycle()

        ImportedImageResult(
            localPath = destFile.absolutePath,
            width = resultW,
            height = resultH
        )
    }

    suspend fun saveBitmapToGallery(
        bitmap: Bitmap,
        format: ExportFormat,
        quality: Int,
        titlePrefix: String = "FAZA_Editz"
    ): SavedGalleryResult = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val safePrefix = titlePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "FAZA_Editz" }
        val displayName = "${safePrefix}_$timestamp.${format.extension}"
        val compressFormat = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val safeQuality = if (format == ExportFormat.PNG) 100 else quality.coerceIn(10, 100)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FAZA Editz")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry")

            var byteSize = 0L
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(compressFormat, safeQuality, out)
                } ?: error("Could not open gallery output stream")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)

                byteSize = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
            SavedGalleryResult(uri = uri, displayName = displayName, byteSize = byteSize)
        } else {
            // API 24-28: save inside app's external Pictures directory (no broad storage permission required)
            // and expose via FileProvider + MediaScanner
            val appPictures = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val outDir = File(appPictures, "FAZA Editz").apply { mkdirs() }
            val outFile = File(outDir, displayName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(compressFormat, safeQuality, out)
            }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf(format.mimeType), null)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            SavedGalleryResult(uri = uri, displayName = displayName, byteSize = outFile.length())
        }
    }

    suspend fun createShareUri(
        bitmap: Bitmap,
        format: ExportFormat,
        quality: Int,
        titlePrefix: String = "FAZA_Editz"
    ): Uri = withContext(Dispatchers.IO) {
        val safePrefix = titlePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "FAZA_Editz" }
        val fileName = "${safePrefix}_${System.currentTimeMillis()}.${format.extension}"
        val shareFile = File(shareCacheDir, fileName)
        val compressFormat = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val safeQuality = if (format == ExportFormat.PNG) 100 else quality.coerceIn(10, 100)
        FileOutputStream(shareFile).use { out ->
            bitmap.compress(compressFormat, safeQuality, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
    }

    suspend fun deleteProjectFiles(projectId: String) = withContext(Dispatchers.IO) {
        File(projectsRootDir, projectId).deleteRecursively()
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
