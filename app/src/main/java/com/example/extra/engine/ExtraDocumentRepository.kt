package com.example.extra.engine

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.extra.model.ExtraDocType
import com.example.extra.model.ExtraRecentDocument
import com.example.extra.model.ExtraSortOption
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/**
 * Local-only document repository for FAZA Extra.
 * Preserves original files by copying SAF imports into workspace storage, manages Recent Documents
 * metadata in SharedPreferences, supports zero-permission MediaStore Downloads export, and shares
 * via FileProvider. Never uploads anything to external servers.
 */
class ExtraDocumentRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("faza_extra_prefs", Context.MODE_PRIVATE)
    private val keyRecents = "recent_documents_v1"

    fun workspaceDir(): File = File(context.filesDir, "faza_extra").apply { mkdirs() }

    fun importsDir(): File = File(workspaceDir(), "imports").apply { mkdirs() }

    fun exportsDir(): File = File(workspaceDir(), "exports").apply { mkdirs() }

    fun cameraDir(): File = File(context.cacheDir, "faza_extra_camera").apply { mkdirs() }

    fun createCameraCaptureFile(): Pair<File, Uri> {
        val file = File(cameraDir(), "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    fun getFileNameFromUri(uri: Uri): String {
        var name: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) name = cursor.getString(idx)
                    }
                }
        }
        return name?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "document_${System.currentTimeMillis()}"
    }

    fun copyUriToImports(uri: Uri): File? = runCatching {
        val originalName = sanitizeName(getFileNameFromUri(uri))
        val target = uniqueFile(importsDir(), originalName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        } ?: return null
        target
    }.getOrNull()

    fun createExportFile(baseTitle: String, extension: String): File {
        val cleanBase = sanitizeName(baseTitle.substringBeforeLast('.')).ifBlank { "FAZA_Extra_Document" }
        val ext = extension.trimStart('.').lowercase(Locale.US)
        return uniqueFile(exportsDir(), "$cleanBase.$ext")
    }

    /**
     * Saves an app-local document to the device's public Downloads/FAZA Extra folder without
     * requiring broad storage permissions (MediaStore on API 29+, app external Downloads fallback on older APIs).
     */
    fun downloadToPublicDownloads(sourceFile: File, displayName: String, mimeType: String): Result<String> {
        if (!sourceFile.exists()) return Result.failure(IllegalArgumentException("File not found"))
        val safeName = sanitizeName(displayName)
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/FAZA Extra")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create file in Downloads")
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { inp -> inp.copyTo(out) }
                } ?: error("Could not write to Downloads")
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
                "Downloads/FAZA Extra/$safeName"
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: exportsDir(),
                    "FAZA Extra"
                ).apply { mkdirs() }
                val dest = uniqueFile(dir, safeName)
                sourceFile.copyTo(dest, overwrite = true)
                dest.absolutePath
            }
        }
    }

    fun shareFile(doc: ExtraRecentDocument): Boolean {
        val file = File(doc.filePath)
        if (!file.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = doc.type.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, doc.name)
                clipData = ClipData.newUri(context.contentResolver, doc.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share ${doc.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    // -------------------- RECENT DOCUMENTS CRUD --------------------

    fun loadRecentDocuments(): List<ExtraRecentDocument> {
        val raw = prefs.getString(keyRecents, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<ExtraRecentDocument>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val path = obj.optString("filePath")
                val file = File(path)
                if (!file.exists()) continue
                list.add(
                    ExtraRecentDocument(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        name = obj.optString("name", file.name),
                        filePath = path,
                        type = runCatching { ExtraDocType.valueOf(obj.optString("type")) }
                            .getOrDefault(ExtraDocType.fromFileName(file.name)),
                        sizeBytes = file.length(),
                        lastModifiedMs = obj.optLong("lastModifiedMs", file.lastModified()),
                        sourceSummary = obj.optString("sourceSummary", "")
                    )
                )
            }
            list.sortedByDescending { it.lastModifiedMs }
        }.getOrDefault(emptyList())
    }

    fun upsertRecentDocument(
        file: File,
        type: ExtraDocType = ExtraDocType.fromFileName(file.name),
        displayName: String = file.name,
        sourceSummary: String = ""
    ): List<ExtraRecentDocument> {
        val current = loadRecentDocuments().toMutableList()
        val existingIdx = current.indexOfFirst { it.filePath == file.absolutePath }
        val item = ExtraRecentDocument(
            id = if (existingIdx >= 0) current[existingIdx].id else UUID.randomUUID().toString(),
            name = displayName,
            filePath = file.absolutePath,
            type = type,
            sizeBytes = file.length(),
            lastModifiedMs = System.currentTimeMillis(),
            sourceSummary = sourceSummary
        )
        if (existingIdx >= 0) {
            current[existingIdx] = item
        } else {
            current.add(0, item)
        }
        val trimmed = current.sortedByDescending { it.lastModifiedMs }.take(80)
        persistRecents(trimmed)
        return trimmed
    }

    fun renameDocument(id: String, newNameRaw: String): List<ExtraRecentDocument> {
        val current = loadRecentDocuments().toMutableList()
        val idx = current.indexOfFirst { it.id == id }
        if (idx < 0) return current
        val doc = current[idx]
        val oldFile = File(doc.filePath)
        val ext = doc.type.extension
        val cleaned = sanitizeName(newNameRaw.substringBeforeLast('.')).ifBlank {
            oldFile.nameWithoutExtension
        }
        val finalName = "$cleaned.$ext"
        val newFile = if (oldFile.exists()) {
            val candidate = uniqueFile(oldFile.parentFile ?: exportsDir(), finalName)
            if (oldFile.renameTo(candidate)) candidate else oldFile
        } else {
            oldFile
        }
        current[idx] = doc.copy(
            name = newFile.name,
            filePath = newFile.absolutePath,
            sizeBytes = newFile.length(),
            lastModifiedMs = System.currentTimeMillis()
        )
        persistRecents(current)
        return current
    }

    fun deleteDocument(id: String): List<ExtraRecentDocument> {
        val current = loadRecentDocuments().toMutableList()
        val target = current.firstOrNull { it.id == id } ?: return current
        runCatching {
            val file = File(target.filePath)
            // Only delete files inside our FAZA Extra workspace directory
            if (file.canonicalPath.startsWith(workspaceDir().canonicalPath)) {
                file.delete()
            }
        }
        current.removeAll { it.id == id }
        persistRecents(current)
        return current
    }

    fun filterAndSort(
        items: List<ExtraRecentDocument>,
        query: String,
        sort: ExtraSortOption
    ): List<ExtraRecentDocument> {
        val q = query.trim().lowercase(Locale.US)
        val filtered = if (q.isEmpty()) items else {
            items.filter {
                it.name.lowercase(Locale.US).contains(q) ||
                    it.type.label.lowercase(Locale.US).contains(q) ||
                    it.sourceSummary.lowercase(Locale.US).contains(q)
            }
        }
        return when (sort) {
            ExtraSortOption.DATE_DESC -> filtered.sortedByDescending { it.lastModifiedMs }
            ExtraSortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase(Locale.US) }
            ExtraSortOption.TYPE_ASC -> filtered.sortedWith(compareBy({ it.type.label }, { it.name.lowercase(Locale.US) }))
        }
    }

    private fun persistRecents(items: List<ExtraRecentDocument>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("filePath", item.filePath)
                    put("type", item.type.name)
                    put("sizeBytes", item.sizeBytes)
                    put("lastModifiedMs", item.lastModifiedMs)
                    put("sourceSummary", item.sourceSummary)
                }
            )
        }
        prefs.edit().putString(keyRecents, arr.toString()).apply()
    }

    private fun sanitizeName(raw: String): String {
        return raw.trim()
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .replace(Regex("""\s+"""), " ")
            .take(80)
            .trim()
            .ifBlank { "document_${System.currentTimeMillis()}" }
    }

    private fun uniqueFile(dir: File, name: String): File {
        dir.mkdirs()
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.')
        val ext = if (name.contains('.')) ".${name.substringAfterLast('.')}" else ""
        var i = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_($i)$ext")
            i++
        }
        return candidate
    }
}
