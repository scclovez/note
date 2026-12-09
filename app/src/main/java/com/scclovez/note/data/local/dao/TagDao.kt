package com.scclovez.note.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.scclovez.note.data.local.entity.NoteTagCrossRef
import com.scclovez.note.data.local.entity.TagEntity
import com.scclovez.note.data.local.entity.TagWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Query(
        """
        SELECT t.id, t.name, t.createdAt,
               COUNT(DISTINCT CASE WHEN n.isTrashed = 0 THEN n.id ELSE NULL END) AS noteCount
        FROM tags t
        LEFT JOIN note_tag_cross_ref nt ON t.id = nt.tagId
        LEFT JOIN notes n ON nt.noteId = n.id
        GROUP BY t.id
        ORDER BY noteCount DESC, t.name COLLATE NOCASE ASC
        """
    )
    fun observeTagsWithCounts(): Flow<List<TagWithCount>>

    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllTags(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getTagByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("UPDATE tags SET name = :newName WHERE id = :tagId")
    suspend fun renameTag(tagId: Long, newName: String)

    @Query("DELETE FROM tags WHERE id = :tagId")
    suspend fun deleteTag(tagId: Long)

    @Query("SELECT * FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun getCrossRefsForNote(noteId: Long): List<NoteTagCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<NoteTagCrossRef>)

    @Query("DELETE FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun deleteCrossRefsForNote(noteId: Long)

    @Query("DELETE FROM note_tag_cross_ref WHERE tagId = :tagId")
    suspend fun deleteCrossRefsForTag(tagId: Long)

    @Transaction
    suspend fun getOrCreateTag(name: String): TagEntity {
        val trimmed = name.trim()
        val existing = getTagByName(trimmed)
        if (existing != null) return existing
        val id = insertTag(TagEntity(name = trimmed))
        return if (id > 0) {
            TagEntity(id = id, name = trimmed)
        } else {
            getTagByName(trimmed)!!
        }
    }

    @Transaction
    suspend fun mergeOrRenameTag(tagId: Long, targetName: String) {
        val trimmed = targetName.trim()
        if (trimmed.isEmpty()) return
        val conflict = getTagByName(trimmed)
        if (conflict == null) {
            renameTag(tagId, trimmed)
        } else if (conflict.id != tagId) {
            // Merge into existing tag
            val affected = getNotesForTag(tagId)
            if (affected.isNotEmpty()) {
                insertCrossRefs(affected.map { NoteTagCrossRef(noteId = it.noteId, tagId = conflict.id, isInline = it.isInline) })
            }
            deleteCrossRefsForTag(tagId)
            deleteTag(tagId)
        }
    }

    @Query("SELECT * FROM note_tag_cross_ref WHERE tagId = :tagId")
    suspend fun getNotesForTag(tagId: Long): List<NoteTagCrossRef>
}
