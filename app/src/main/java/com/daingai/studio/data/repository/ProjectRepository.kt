package com.daingai.studio.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.daingai.studio.data.local.ProjectDao
import com.daingai.studio.data.local.ProjectEntity
import com.daingai.studio.domain.model.DesignProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

class ProjectRepository(
    private val dao: ProjectDao,
    private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true; classDiscriminator = "type"; encodeDefaults = true }

    fun observeProjects(): Flow<List<DesignProject>> = dao.observeAll().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<DesignProject>(it.json) }.getOrNull() }
    }

    suspend fun getProject(id: String): DesignProject? = withContext(Dispatchers.IO) {
        dao.getById(id)?.let { runCatching { json.decodeFromString<DesignProject>(it.json) }.getOrNull() }
    }

    suspend fun saveProject(project: DesignProject, thumbnail: Bitmap? = null): DesignProject = withContext(Dispatchers.IO) {
        val thumbPath = thumbnail?.let { saveThumbnail(project.id, it) } ?: project.thumbnailPath
        val updated = project.copy(updatedAt = System.currentTimeMillis(), thumbnailPath = thumbPath)
        val entity = ProjectEntity(
            id = updated.id,
            name = updated.name,
            width = updated.width,
            height = updated.height,
            json = json.encodeToString(updated),
            thumbnailPath = updated.thumbnailPath,
            createdAt = updated.createdAt,
            updatedAt = updated.updatedAt
        )
        dao.upsert(entity)
        updated
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
        File(context.filesDir, "thumbnails/$id.png").delete()
    }

    suspend fun duplicateProject(id: String): DesignProject? = withContext(Dispatchers.IO) {
        val src = getProject(id) ?: return@withContext null
        val copy = src.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = src.name + " Copy",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            thumbnailPath = null
        )
        saveProject(copy)
    }

    private fun saveThumbnail(projectId: String, bitmap: Bitmap): String {
        val dir = File(context.filesDir, "thumbnails").apply { mkdirs() }
        val file = File(dir, "$projectId.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
        }
        return file.absolutePath
    }
}
