package com.example.doc

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.min

/**
 * Pure-Kotlin PDF 1.4, JPG, Long Image, ZIP, Gallery, and Email exporter for FAZA Doc.
 * Supports:
 *  - High-clarity A4 PDF embedding JPEG streams directly (compact & sharp)
 *  - Standard PDF 1.4 RC4-128 password encryption (/Encrypt /V 2 /R 3)
 *  - Optional Searchable OCR metadata text layer (/Tr 3 invisible text)
 *  - Long JPG vertical stitching & ZIP archive creation
 *  - Zero-permission MediaStore Gallery save & Android PdfRenderer PDF import
 */
object FazaDocPdfExporter {

    private val PDF_PADDING = byteArrayOf(
        0x28, 0xBF.toByte(), 0x4E, 0x5E, 0x4E, 0x75, 0x8A.toByte(), 0x41,
        0x64, 0x00, 0x4E, 0x56, 0xFF.toByte(), 0xFA.toByte(), 0x01, 0x08,
        0x2E, 0x2E, 0x00, 0xB6.toByte(), 0xD0.toByte(), 0x68, 0x3E, 0x80.toByte(),
        0x2F, 0x0C, 0xA9.toByte(), 0xFE.toByte(), 0x64, 0x53, 0x69, 0x7A
    )

    fun exportDirectory(context: Context): File {
        return File(context.cacheDir, "faza_doc_exports").apply { mkdirs() }
    }

    fun sanitizeFileName(raw: String, fallback: String = "FAZA_Doc"): String {
        val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9._\\- ]"), "_").take(64).trim()
        return if (cleaned.isBlank()) fallback else cleaned
    }

    /**
     * Exports a FAZA Doc according to the user's Share/Export sheet options and returns the resulting File + MIME type.
     */
    fun exportDocument(
        context: Context,
        document: FazaDocItem,
        options: DocShareOptions
    ): Pair<File, String>? {
        val (files, mime) = exportDocumentFiles(context, document, options) ?: return null
        val first = files.firstOrNull() ?: return null
        return first to mime
    }

    /**
     * Exports a FAZA Doc into one or more shareable Files + MIME type.
     * When [DocShareOptions.format] is [DocExportFormat.IMAGE_JPG] and [DocShareOptions.createZip] is false,
     * all pages are returned as individual `.jpg` files (`image/jpeg`) rather than forcing a `.zip` archive.
     */
    fun exportDocumentFiles(
        context: Context,
        document: FazaDocItem,
        options: DocShareOptions
    ): Pair<List<File>, String>? {
        if (document.pages.isEmpty()) return null
        val dir = exportDirectory(context)
        val baseName = sanitizeFileName(document.title)
        val stamp = System.currentTimeMillis()
        val batchDir = File(dir, "exp_$stamp").apply { mkdirs() }

        return when {
            options.format == DocExportFormat.PDF -> {
                val pdfFile = File(batchDir, "$baseName.pdf")
                val ok = buildA4Pdf(
                    document = document,
                    outputFile = pdfFile,
                    qualityLevel = options.qualityLevel,
                    highCompression = options.highCompression,
                    searchableOcr = options.searchableOcr,
                    password = if (options.passwordProtected) options.password.trim() else null
                )
                if (!ok) return null
                if (options.createZip) {
                    val zipFile = File(batchDir, "$baseName.zip")
                    if (zipFiles(listOf(pdfFile to "$baseName.pdf"), zipFile)) {
                        listOf(zipFile) to "application/zip"
                    } else null
                } else {
                    listOf(pdfFile) to "application/pdf"
                }
            }

            options.createLongImage -> {
                val longFile = File(batchDir, "${baseName}_long.jpg")
                val created = FazaDocImageEngine.stitchLongImage(
                    pagePaths = document.pages.map { it.processedPath },
                    outputFile = longFile,
                    qualityLevel = options.qualityLevel,
                    highCompression = options.highCompression
                ) ?: return null
                if (options.createZip) {
                    val zipFile = File(batchDir, "$baseName.zip")
                    if (zipFiles(listOf(created to "${baseName}_long.jpg"), zipFile)) {
                        listOf(zipFile) to "application/zip"
                    } else null
                } else {
                    listOf(created) to "image/jpeg"
                }
            }

            else -> {
                val pageFiles = document.pages.mapIndexedNotNull { idx, page ->
                    val bytes = FazaDocImageEngine.recompressImageBytes(
                        imagePath = page.processedPath,
                        qualityLevel = options.qualityLevel,
                        highCompression = options.highCompression
                    ) ?: return@mapIndexedNotNull null
                    val fileName = if (document.pages.size == 1) {
                        "$baseName.jpg"
                    } else {
                        "${baseName}_page_${idx + 1}.jpg"
                    }
                    val f = File(batchDir, fileName)
                    f.writeBytes(bytes)
                    f
                }
                if (pageFiles.isEmpty()) return null
                if (options.createZip) {
                    val zipFile = File(batchDir, "${baseName}_images.zip")
                    val zipEntries = pageFiles.map { it to it.name }
                    if (zipFiles(zipEntries, zipFile)) {
                        listOf(zipFile) to "application/zip"
                    } else null
                } else {
                    pageFiles to "image/jpeg"
                }
            }
        }
    }

    /**
     * Generates a clean A4 PDF (595 x 842 pt) with optional RC4-128 password protection and searchable text layer.
     */
    fun buildA4Pdf(
        document: FazaDocItem,
        outputFile: File,
        qualityLevel: DocQualityLevel = DocQualityLevel.HIGH,
        highCompression: Boolean = false,
        searchableOcr: Boolean = false,
        password: String? = null
    ): Boolean {
        val pageImages = document.pages.mapNotNull { page ->
            val jpegBytes = FazaDocImageEngine.recompressImageBytes(
                imagePath = page.processedPath,
                qualityLevel = qualityLevel,
                highCompression = highCompression
            ) ?: return@mapNotNull null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return@mapNotNull null
            Triple(jpegBytes, opts.outWidth, opts.outHeight)
        }
        if (pageImages.isEmpty()) return false

        val pageW = 595f
        val pageH = 842f
        val margin = 18f

        val fileIdBytes = MessageDigest.getInstance("MD5")
            .digest("${document.id}:${System.currentTimeMillis()}".toByteArray(StandardCharsets.UTF_8))
        val fileIdHex = fileIdBytes.joinToString("") { "%02x".format(it) }

        val encryptionKey: ByteArray?
        val oValue: ByteArray?
        val uValue: ByteArray?
        val pValue = -4 // Allow printing & copying once password unlocked
        if (!password.isNullOrBlank()) {
            val ownerKey = computeOwnerValue(password, password)
            val key = computeEncryptionKey(password, ownerKey, pValue, fileIdBytes)
            val userKey = computeUserValue(key, fileIdBytes)
            encryptionKey = key
            oValue = ownerKey
            uValue = userKey
        } else {
            encryptionKey = null
            oValue = null
            uValue = null
        }

        // Object numbering:
        // 1 = Catalog
        // 2 = Pages
        // 3 = Helvetica Font (used when searchableOcr = true)
        // For each page i (0..n-1):
        //   pageObj = 4 + i*3
        //   imgObj  = 5 + i*3
        //   cntObj  = 6 + i*3
        // Optional encryptObj = 4 + n*3
        val pageCount = pageImages.size
        val encryptObjNum = if (encryptionKey != null) 4 + pageCount * 3 else -1
        val totalObjects = if (encryptObjNum > 0) encryptObjNum else 3 + pageCount * 3

        val out = ByteArrayOutputStream()
        val offsets = LongArray(totalObjects + 1)

        fun writeAscii(s: String) {
            out.write(s.toByteArray(StandardCharsets.ISO_8859_1))
        }

        writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")

        // Obj 1: Catalog
        offsets[1] = out.size().toLong()
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // Obj 2: Pages
        val kids = (0 until pageCount).joinToString(" ") { "${4 + it * 3} 0 R" }
        offsets[2] = out.size().toLong()
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [ $kids ] /Count $pageCount >>\nendobj\n")

        // Obj 3: Standard Helvetica font
        offsets[3] = out.size().toLong()
        writeAscii("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")

        // Pages + Images + Content Streams
        pageImages.forEachIndexed { idx, (rawJpeg, imgW, imgH) ->
            val pageObjNum = 4 + idx * 3
            val imgObjNum = 5 + idx * 3
            val cntObjNum = 6 + idx * 3

            val availW = pageW - margin * 2f
            val availH = pageH - margin * 2f
            val scale = min(availW / imgW.toFloat(), availH / imgH.toFloat())
            val drawW = imgW * scale
            val drawH = imgH * scale
            val drawX = (pageW - drawW) / 2f
            val drawY = (pageH - drawH) / 2f

            // Page object
            offsets[pageObjNum] = out.size().toLong()
            writeAscii(
                "$pageObjNum 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${pageW.toInt()} ${pageH.toInt()}] " +
                    "/Resources << /XObject << /Im0 $imgObjNum 0 R >> /Font << /F1 3 0 R >> >> " +
                    "/Contents $cntObjNum 0 R >>\nendobj\n"
            )

            // Image XObject
            val jpegStream = if (encryptionKey != null) {
                rc4(objectKey(encryptionKey, imgObjNum), rawJpeg)
            } else {
                rawJpeg
            }
            offsets[imgObjNum] = out.size().toLong()
            writeAscii(
                "$imgObjNum 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image /Width $imgW /Height $imgH " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegStream.size} >>\n" +
                    "stream\n"
            )
            out.write(jpegStream)
            writeAscii("\nendstream\nendobj\n")

            // Content Stream (Image + optional invisible searchable OCR layer)
            val contentBuilder = StringBuilder()
            contentBuilder.append("q\n")
            contentBuilder.append(String.format(java.util.Locale.US, "%.2f 0 0 %.2f %.2f %.2f cm\n", drawW, drawH, drawX, drawY))
            contentBuilder.append("/Im0 Do\nQ\n")
            if (searchableOcr) {
                val safeTitle = document.title.replace("(", "[").replace(")", "]").replace("\\", "/")
                contentBuilder.append("BT /F1 8 Tf 3 Tr 24 24 Td (FAZA Doc: $safeTitle - Page ${idx + 1} of $pageCount - ${document.folderName}) Tj ET\n")
            }
            val rawContent = contentBuilder.toString().toByteArray(StandardCharsets.ISO_8859_1)
            val finalContent = if (encryptionKey != null) {
                rc4(objectKey(encryptionKey, cntObjNum), rawContent)
            } else {
                rawContent
            }
            offsets[cntObjNum] = out.size().toLong()
            writeAscii("$cntObjNum 0 obj\n<< /Length ${finalContent.size} >>\nstream\n")
            out.write(finalContent)
            writeAscii("\nendstream\nendobj\n")
        }

        // Optional Encrypt Dictionary
        if (encryptObjNum > 0 && oValue != null && uValue != null) {
            val oHex = oValue.joinToString("") { "%02x".format(it) }
            val uHex = uValue.joinToString("") { "%02x".format(it) }
            offsets[encryptObjNum] = out.size().toLong()
            writeAscii(
                "$encryptObjNum 0 obj\n" +
                    "<< /Filter /Standard /V 2 /R 3 /Length 128 /P $pValue /O <$oHex> /U <$uHex> >>\n" +
                    "endobj\n"
            )
        }

        val xrefOffset = out.size().toLong()
        writeAscii("xref\n0 ${totalObjects + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (i in 1..totalObjects) {
            writeAscii(String.format(java.util.Locale.US, "%010d 00000 n \n", offsets[i]))
        }

        val encryptTrailer = if (encryptObjNum > 0) " /Encrypt $encryptObjNum 0 R" else ""
        writeAscii(
            "trailer\n<< /Size ${totalObjects + 1} /Root 1 0 R$encryptTrailer /ID [<$fileIdHex> <$fileIdHex>] >>\n" +
                "startxref\n$xrefOffset\n%%EOF\n"
        )

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { it.write(out.toByteArray()) }
        return true
    }

    private fun padPassword(pwd: String): ByteArray {
        val src = pwd.toByteArray(StandardCharsets.ISO_8859_1)
        val out = ByteArray(32)
        val copyLen = min(src.size, 32)
        System.arraycopy(src, 0, out, 0, copyLen)
        if (copyLen < 32) {
            System.arraycopy(PDF_PADDING, 0, out, copyLen, 32 - copyLen)
        }
        return out
    }

    private fun computeOwnerValue(ownerPwd: String, userPwd: String): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        var digest = md5.digest(padPassword(ownerPwd))
        repeat(50) {
            digest = md5.digest(digest)
        }
        val key = digest.copyOf(16)
        var data = padPassword(userPwd)
        for (i in 0 until 20) {
            val iterKey = ByteArray(16) { idx -> (key[idx].toInt() xor i).toByte() }
            data = rc4(iterKey, data)
        }
        return data
    }

    private fun computeEncryptionKey(
        userPwd: String,
        ownerValue: ByteArray,
        pValue: Int,
        fileId: ByteArray
    ): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        md5.update(padPassword(userPwd))
        md5.update(ownerValue)
        md5.update(
            byteArrayOf(
                (pValue and 0xFF).toByte(),
                ((pValue ushr 8) and 0xFF).toByte(),
                ((pValue ushr 16) and 0xFF).toByte(),
                ((pValue ushr 24) and 0xFF).toByte()
            )
        )
        md5.update(fileId)
        var digest = md5.digest()
        repeat(50) {
            digest = md5.digest(digest.copyOf(16))
        }
        return digest.copyOf(16)
    }

    private fun computeUserValue(encKey: ByteArray, fileId: ByteArray): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        md5.update(PDF_PADDING)
        md5.update(fileId)
        var data = md5.digest()
        for (i in 0 until 20) {
            val iterKey = ByteArray(encKey.size) { idx -> (encKey[idx].toInt() xor i).toByte() }
            data = rc4(iterKey, data)
        }
        val out = ByteArray(32)
        System.arraycopy(data, 0, out, 0, 16)
        return out
    }

    private fun objectKey(encKey: ByteArray, objNum: Int): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        md5.update(encKey)
        md5.update(
            byteArrayOf(
                (objNum and 0xFF).toByte(),
                ((objNum ushr 8) and 0xFF).toByte(),
                ((objNum ushr 16) and 0xFF).toByte(),
                0,
                0
            )
        )
        return md5.digest().copyOf(16)
    }

    private fun rc4(key: ByteArray, input: ByteArray): ByteArray {
        val s = IntArray(256) { it }
        var j = 0
        for (i in 0 until 256) {
            j = (j + s[i] + (key[i % key.size].toInt() and 0xFF)) and 0xFF
            val tmp = s[i]
            s[i] = s[j]
            s[j] = tmp
        }
        val out = ByteArray(input.size)
        var i = 0
        j = 0
        for (k in input.indices) {
            i = (i + 1) and 0xFF
            j = (j + s[i]) and 0xFF
            val tmp = s[i]
            s[i] = s[j]
            s[j] = tmp
            val rnd = s[(s[i] + s[j]) and 0xFF]
            out[k] = (input[k].toInt() xor rnd).toByte()
        }
        return out
    }

    fun zipFiles(entries: List<Pair<File, String>>, outputZip: File): Boolean {
        return runCatching {
            outputZip.parentFile?.mkdirs()
            ZipOutputStream(FileOutputStream(outputZip)).use { zos ->
                val buf = ByteArray(16 * 1024)
                entries.forEach { (file, entryName) ->
                    if (file.exists()) {
                        zos.putNextEntry(ZipEntry(entryName))
                        FileInputStream(file).use { fis ->
                            while (true) {
                                val read = fis.read(buf)
                                if (read <= 0) break
                                zos.write(buf, 0, read)
                            }
                        }
                        zos.closeEntry()
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Saves all pages of a document into the device Gallery (Pictures/FAZA Doc) via MediaStore.
     */
    fun saveDocumentToGallery(context: Context, document: FazaDocItem): Int {
        var savedCount = 0
        val resolver = context.contentResolver
        val baseName = sanitizeFileName(document.title)
        document.pages.forEachIndexed { idx, page ->
            val srcFile = File(page.processedPath)
            if (!srcFile.exists()) return@forEachIndexed
            val displayName = if (document.pages.size == 1) {
                "$baseName.jpg"
            } else {
                "${baseName}_page_${idx + 1}.jpg"
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FAZA Doc")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            runCatching {
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching
                resolver.openOutputStream(uri)?.use { os ->
                    FileInputStream(srcFile).use { fis -> fis.copyTo(os) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                    resolver.update(uri, done, null, null)
                }
                savedCount++
            }
        }
        return savedCount
    }

    /**
     * Renders pages from an imported external PDF URI into JPEG files using Android PdfRenderer.
     */
    fun renderPdfUriToImages(context: Context, pdfUri: Uri, targetDir: File): List<File> {
        val outFiles = mutableListOf<File>()
        runCatching {
            context.contentResolver.openFileDescriptor(pdfUri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val maxPages = min(renderer.pageCount, 30)
                    for (i in 0 until maxPages) {
                        renderer.openPage(i).use { page ->
                            val scale = (1440f / page.width.coerceAtLeast(1)).coerceIn(1f, 2.5f)
                            val w = (page.width * scale).toInt().coerceAtLeast(1)
                            val h = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            targetDir.mkdirs()
                            val file = File(targetDir, "pdf_import_${System.currentTimeMillis()}_$i.jpg")
                            FileOutputStream(file).use { fos ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                            }
                            bmp.recycle()
                            outFiles.add(file)
                        }
                    }
                }
            }
        }
        return outFiles
    }

    fun getFileProviderUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun launchShareIntent(context: Context, file: File, mimeType: String, title: String) {
        launchShareIntent(context, listOf(file), mimeType, title)
    }

    fun launchShareIntent(context: Context, files: List<File>, mimeType: String, title: String) {
        val uris = files.filter { it.exists() }.mapNotNull { file ->
            runCatching { getFileProviderUri(context, file) }.getOrNull()
        }
        if (uris.isEmpty()) {
            Toast.makeText(context, "No exported files found to share", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val intent = if (uris.size == 1) {
                val uri = uris.first()
                Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    clipData = ClipData.newUri(context.contentResolver, title, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                val uriList = ArrayList(uris)
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = mimeType
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uriList)
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    val clip = ClipData.newUri(context.contentResolver, title, uriList.first())
                    for (i in 1 until uriList.size) {
                        clip.addItem(ClipData.Item(uriList[i]))
                    }
                    clipData = clip
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val chooser = Intent.createChooser(intent, "Share $title").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "No compatible app found to share", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchEmailIntent(context: Context, file: File, mimeType: String, docTitle: String) {
        runCatching {
            val uri = getFileProviderUri(context, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_SUBJECT, "FAZA Doc: $docTitle")
                putExtra(Intent.EXTRA_TEXT, "Attached document \"$docTitle\" scanned with FAZA Doc.")
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(context.contentResolver, docTitle, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Send to Email").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "No email app available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchOpenPdfViewer(context: Context, pdfFile: File) {
        runCatching {
            val uri = getFileProviderUri(context, pdfFile)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                clipData = ClipData.newUri(context.contentResolver, pdfFile.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(viewIntent, "Open PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            Toast.makeText(context, "No PDF viewer app installed", Toast.LENGTH_SHORT).show()
        }
    }
}
