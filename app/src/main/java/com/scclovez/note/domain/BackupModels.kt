package com.scclovez.note.domain

import kotlinx.serialization.Serializable

@Serializable
data class SparkNoteBackup(
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val notes: List<BackupNote>,
    val tags: List<BackupTag>
)

@Serializable
data class BackupTag(
    val name: String,
    val createdAt: Long
)

@Serializable
data class BackupNote(
    val title: String,
    val content: String,
    val colorId: String,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isTrashed: Boolean,
    val trashedAt: Long? = null,
    val reminderAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val checklistItems: List<BackupChecklistItem> = emptyList(),
    val images: List<BackupImage> = emptyList(),
    val tags: List<BackupTagRef> = emptyList()
)

@Serializable
data class BackupChecklistItem(
    val text: String,
    val isChecked: Boolean,
    val sortOrder: Int
)

@Serializable
data class BackupImage(
    val fileName: String,
    val sortOrder: Int,
    val createdAt: Long
)

@Serializable
data class BackupTagRef(
    val name: String,
    val isInline: Boolean
)
