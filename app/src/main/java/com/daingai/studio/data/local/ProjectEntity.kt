package com.daingai.studio.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val json: String,
    val thumbnailPath: String?,
    val createdAt: Long,
    val updatedAt: Long
)
