package com.scclovez.note.data.local.entity

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class NoteWithDetails(
    @Embedded
    val note: NoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val checklistItems: List<ChecklistItemEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val images: List<ImageAttachmentEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = NoteTagCrossRef::class,
            parentColumn = "noteId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity> = emptyList()
) {
    val orderedChecklist: List<ChecklistItemEntity>
        get() = checklistItems.sortedBy { it.sortOrder }

    val orderedImages: List<ImageAttachmentEntity>
        get() = images.sortedBy { it.sortOrder }
}

data class TagWithCount(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val noteCount: Int
)
