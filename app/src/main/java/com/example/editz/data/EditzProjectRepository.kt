package com.example.editz.data

import android.net.Uri
import com.example.editz.model.EditzProject
import com.example.editz.model.EditzProjectSerializer
import com.example.editz.model.EditzProjectSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EditzProjectRepository @Inject constructor(
    private val dao: EditzProjectDao,
    private val fileStorage: EditzFileStorage
) {

    fun observeProjectSummaries(): Flow<List<EditzProjectSummary>> =
        dao.observeAll().map { entities ->
            entities.map { entity ->
                EditzProjectSummary(
                    id = entity.id,
                    title = entity.title,
                    baseImagePath = entity.baseImagePath,
                    layerCount = entity.layerCount,
                    updatedAtMs = entity.updatedAtMs
                )
            }
        }

    suspend fun getLatestActiveProject(): EditzProject? = withContext(Dispatchers.IO) {
        val entity = dao.getLatestActive() ?: dao.getMostRecent() ?: return@withContext null
        EditzProjectSerializer.fromJson(entity.projectJson)
    }

    suspend fun loadProject(id: String): EditzProject? = withContext(Dispatchers.IO) {
        val entity = dao.getById(id) ?: return@withContext null
        EditzProjectSerializer.fromJson(entity.projectJson)
    }

    suspend fun saveProject(project: EditzProject) = withContext(Dispatchers.IO) {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        val json = EditzProjectSerializer.toJson(updated)
        dao.clearLastActive()
        dao.upsert(
            EditzProjectEntity(
                id = updated.id,
                title = updated.title,
                baseImagePath = updated.baseImagePath,
                layerCount = updated.layers.size,
                projectJson = json,
                updatedAtMs = updated.updatedAtMs,
                isLastActive = true
            )
        )
    }

    suspend fun importImageForProject(uri: Uri, projectId: String): ImportedImageResult =
        fileStorage.importPickedImage(uri, projectId)

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        dao.deleteById(projectId)
        fileStorage.deleteProjectFiles(projectId)
    }
}
