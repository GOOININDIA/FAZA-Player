package com.example.editor

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class EditorProjectRepository(context: Context) {

    private val rootDir = File(context.filesDir, "faza_editor").apply {
        if (!exists()) mkdirs()
    }
    private val projectsFile = File(rootDir, "projects.json")
    private val draftFile = File(rootDir, "active_draft.json")
    private val favoritesFile = File(rootDir, "favorites.json")
    private val customPresetsFile = File(rootDir, "custom_presets.json")

    suspend fun loadFavoriteUris(): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!favoritesFile.exists()) return@runCatching emptySet()
            val arr = JSONArray(favoritesFile.readText())
            buildSet {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }.getOrDefault(emptySet())
    }

    suspend fun saveFavoriteUris(uris: Set<String>) = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONArray()
            uris.forEach { arr.put(it) }
            atomicWriteText(favoritesFile, arr.toString())
        }
    }

    suspend fun loadProjects(): List<EditorProjectRecord> = withContext(Dispatchers.IO) {
        runCatching {
            if (!projectsFile.exists()) return@runCatching emptyList()
            val arr = JSONArray(projectsFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    EditorProjectRecord.fromJson(arr.optJSONObject(i))?.let { add(it) }
                }
            }.sortedByDescending { it.updatedAtMillis }
        }.getOrDefault(emptyList())
    }

    suspend fun saveProject(record: EditorProjectRecord): List<EditorProjectRecord> = withContext(Dispatchers.IO) {
        val current = loadProjects().filterNot { it.photoUriString == record.photoUriString }
        val updated = (listOf(record) + current).take(60)
        runCatching {
            val arr = JSONArray()
            updated.forEach { arr.put(it.toJson()) }
            atomicWriteText(projectsFile, arr.toString())
        }
        updated
    }

    suspend fun deleteProject(photoUriString: String): List<EditorProjectRecord> = withContext(Dispatchers.IO) {
        val updated = loadProjects().filterNot { it.photoUriString == photoUriString }
        runCatching {
            val arr = JSONArray()
            updated.forEach { arr.put(it.toJson()) }
            atomicWriteText(projectsFile, arr.toString())
        }
        updated
    }

    suspend fun loadActiveDraft(): EditorProjectRecord? = withContext(Dispatchers.IO) {
        runCatching {
            if (!draftFile.exists()) return@runCatching null
            EditorProjectRecord.fromJson(JSONObject(draftFile.readText()))
        }.getOrNull()
    }

    suspend fun saveActiveDraft(record: EditorProjectRecord) = withContext(Dispatchers.IO) {
        runCatching {
            atomicWriteText(draftFile, record.toJson().toString())
        }
    }

    suspend fun clearActiveDraft() = withContext(Dispatchers.IO) {
        runCatching {
            if (draftFile.exists()) draftFile.delete()
        }
    }

    suspend fun loadCustomPresets(): List<EditorPreset> = withContext(Dispatchers.IO) {
        runCatching {
            if (!customPresetsFile.exists()) return@runCatching emptyList()
            val arr = JSONArray(customPresetsFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(EditorPreset.fromJson(it)) }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveCustomPreset(preset: EditorPreset): List<EditorPreset> = withContext(Dispatchers.IO) {
        val existing = loadCustomPresets().filterNot { it.id == preset.id }
        val updated = (listOf(preset) + existing).take(40)
        runCatching {
            val arr = JSONArray()
            updated.forEach { arr.put(it.toJson()) }
            atomicWriteText(customPresetsFile, arr.toString())
        }
        updated
    }

    suspend fun deleteCustomPreset(presetId: String): List<EditorPreset> = withContext(Dispatchers.IO) {
        val updated = loadCustomPresets().filterNot { it.id == presetId }
        runCatching {
            val arr = JSONArray()
            updated.forEach { arr.put(it.toJson()) }
            atomicWriteText(customPresetsFile, arr.toString())
        }
        updated
    }

    private fun atomicWriteText(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            tmp.delete()
        }
    }
}
