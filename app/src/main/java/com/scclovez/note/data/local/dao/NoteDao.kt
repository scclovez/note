package com.scclovez.note.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.scclovez.note.data.local.entity.ChecklistItemEntity
import com.scclovez.note.data.local.entity.ImageAttachmentEntity
import com.scclovez.note.data.local.entity.NoteEntity
import com.scclovez.note.data.local.entity.NoteWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Transaction
    @Query(
        """
        SELECT DISTINCT n.* FROM notes n
        LEFT JOIN checklist_items c ON n.id = c.noteId
        LEFT JOIN note_tag_cross_ref nt ON n.id = nt.noteId
        LEFT JOIN tags t ON nt.tagId = t.id
        WHERE n.isTrashed = 0 AND n.isArchived = 0
          AND (:tagId IS NULL OR n.id IN (SELECT noteId FROM note_tag_cross_ref WHERE tagId = :tagId))
          AND (
              :query = ''
              OR n.title LIKE '%' || :query || '%'
              OR n.content LIKE '%' || :query || '%'
              OR c.text LIKE '%' || :query || '%'
              OR t.name LIKE '%' || :query || '%'
          )
        ORDER BY n.isPinned DESC, n.updatedAt DESC
        """
    )
    fun observeActiveNotes(query: String, tagId: Long?): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isTrashed = 0 AND isArchived = 1
        ORDER BY updatedAt DESC
        """
    )
    fun observeArchivedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isTrashed = 1
        ORDER BY trashedAt DESC, updatedAt DESC
        """
    )
    fun observeTrashedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    fun observeNoteById(noteId: Long): Flow<NoteWithDetails?>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNoteById(noteId: Long): NoteWithDetails?

    @Transaction
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun getAllNotesSnapshot(): List<NoteWithDetails>

    @Query("SELECT * FROM notes WHERE reminderAt IS NOT NULL AND reminderAt > :now AND isTrashed = 0")
    suspend fun getFutureReminderNotes(now: Long): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE isTrashed = 1 AND trashedAt IS NOT NULL AND trashedAt <= :cutoffMillis")
    suspend fun getExpiredTrashedNotes(cutoffMillis: Long): List<NoteEntity>

    @Query("SELECT fileName FROM image_attachments WHERE noteId IN (:noteIds)")
    suspend fun getImageFileNamesForNotes(noteIds: List<Long>): List<String>

    @Query("SELECT DISTINCT fileName FROM image_attachments")
    suspend fun getAllReferencedImageFileNames(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM checklist_items WHERE noteId = :noteId")
    suspend fun deleteChecklistForNote(noteId: Long)

    @Query("UPDATE checklist_items SET isChecked = :isChecked WHERE id = :itemId")
    suspend fun updateChecklistItemChecked(itemId: Long, isChecked: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImages(images: List<ImageAttachmentEntity>)

    @Query("DELETE FROM image_attachments WHERE noteId = :noteId")
    suspend fun deleteImagesForNote(noteId: Long)

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id IN (:noteIds)")
    suspend fun setPinned(noteIds: List<Long>, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET colorId = :colorId, updatedAt = :updatedAt WHERE id IN (:noteIds)")
    suspend fun setColor(noteIds: List<Long>, colorId: String, updatedAt: Long)

    @Query("UPDATE notes SET isArchived = :archived, isPinned = CASE WHEN :archived = 1 THEN 0 ELSE isPinned END, updatedAt = :updatedAt WHERE id IN (:noteIds)")
    suspend fun setArchived(noteIds: List<Long>, archived: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isTrashed = 1, isPinned = 0, trashedAt = :trashedAt, reminderAt = NULL, updatedAt = :trashedAt WHERE id IN (:noteIds)")
    suspend fun moveToTrash(noteIds: List<Long>, trashedAt: Long)

    @Query("UPDATE notes SET isTrashed = 0, trashedAt = NULL, updatedAt = :updatedAt WHERE id IN (:noteIds)")
    suspend fun restoreFromTrash(noteIds: List<Long>, updatedAt: Long)

    @Query("UPDATE notes SET reminderAt = :reminderAt WHERE id = :noteId")
    suspend fun updateReminder(noteId: Long, reminderAt: Long?)

    @Query("DELETE FROM notes WHERE id IN (:noteIds)")
    suspend fun deleteNotesByIds(noteIds: List<Long>)
}
