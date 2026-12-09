package com.scclovez.note.data.repository

import androidx.room.withTransaction
import com.scclovez.note.data.local.SparkNoteDatabase
import com.scclovez.note.data.local.entity.ChecklistItemEntity
import com.scclovez.note.data.local.entity.ImageAttachmentEntity
import com.scclovez.note.data.local.entity.NoteEntity
import com.scclovez.note.data.local.entity.NoteTagCrossRef
import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.local.entity.TagWithCount
import com.scclovez.note.data.storage.ImageStorageManager
import com.scclovez.note.domain.HashtagParser
import com.scclovez.note.domain.TrashPolicy
import kotlinx.coroutines.flow.Flow

data class DraftChecklistItem(
    val id: Long = 0L,
    val text: String,
    val isChecked: Boolean = false
)

class NoteRepository(
    private val database: SparkNoteDatabase,
    private val imageStorage: ImageStorageManager
) {
    private val noteDao = database.noteDao()
    private val tagDao = database.tagDao()

    fun observeActiveNotes(query: String, tagId: Long?): Flow<List<NoteWithDetails>> =
        noteDao.observeActiveNotes(query.trim(), tagId)

    fun observeArchivedNotes(): Flow<List<NoteWithDetails>> =
        noteDao.observeArchivedNotes()

    fun observeTrashedNotes(): Flow<List<NoteWithDetails>> =
        noteDao.observeTrashedNotes()

    fun observeNoteById(noteId: Long): Flow<NoteWithDetails?> =
        noteDao.observeNoteById(noteId)

    suspend fun getNoteById(noteId: Long): NoteWithDetails? =
        noteDao.getNoteById(noteId)

    fun observeTagsWithCounts(): Flow<List<TagWithCount>> =
        tagDao.observeTagsWithCounts()

    suspend fun getCrossRefsForNote(noteId: Long): List<NoteTagCrossRef> =
        tagDao.getCrossRefsForNote(noteId)

    suspend fun saveNoteWithDetails(
        noteId: Long?,
        title: String,
        content: String,
        colorId: String,
        isPinned: Boolean,
        isArchived: Boolean,
        reminderAt: Long?,
        checklist: List<DraftChecklistItem>,
        imageFileNames: List<String>,
        manualTagNames: List<String>,
        createdAt: Long? = null
    ): Long {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim()
        val cleanContent = content.trimEnd()
        val cleanChecklist = checklist.filter { it.text.isNotBlank() }
        val inlineTags = HashtagParser.extractTags(cleanContent)

        return database.withTransaction {
            val savedId = if (noteId == null || noteId <= 0L) {
                noteDao.insertNote(
                    NoteEntity(
                        title = cleanTitle,
                        content = cleanContent,
                        colorId = colorId,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        isTrashed = false,
                        trashedAt = null,
                        reminderAt = reminderAt,
                        createdAt = createdAt ?: now,
                        updatedAt = now
                    )
                )
            } else {
                val existing = noteDao.getNoteById(noteId)?.note
                val entity = NoteEntity(
                    id = noteId,
                    title = cleanTitle,
                    content = cleanContent,
                    colorId = colorId,
                    isPinned = isPinned,
                    isArchived = isArchived,
                    isTrashed = existing?.isTrashed ?: false,
                    trashedAt = existing?.trashedAt,
                    reminderAt = reminderAt,
                    createdAt = existing?.createdAt ?: createdAt ?: now,
                    updatedAt = now
                )
                noteDao.updateNote(entity)
                noteId
            }

            noteDao.deleteChecklistForNote(savedId)
            if (cleanChecklist.isNotEmpty()) {
                noteDao.insertChecklistItems(
                    cleanChecklist.mapIndexed { index, item ->
                        ChecklistItemEntity(
                            noteId = savedId,
                            text = item.text.trim(),
                            isChecked = item.isChecked,
                            sortOrder = index
                        )
                    }
                )
            }

            noteDao.deleteImagesForNote(savedId)
            if (imageFileNames.isNotEmpty()) {
                noteDao.insertImages(
                    imageFileNames.mapIndexed { index, fileName ->
                        ImageAttachmentEntity(
                            noteId = savedId,
                            fileName = fileName,
                            sortOrder = index
                        )
                    }
                )
            }

            // Merge inline + manual tags cleanly
            tagDao.deleteCrossRefsForNote(savedId)
            val tagStatusMap = linkedMapOf<String, Boolean>() // tagName -> isInline
            manualTagNames.map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                tagStatusMap[it] = false
            }
            inlineTags.forEach {
                tagStatusMap[it] = true
            }

            if (tagStatusMap.isNotEmpty()) {
                val refs = tagStatusMap.map { (name, isInline) ->
                    val tag = tagDao.getOrCreateTag(name)
                    NoteTagCrossRef(noteId = savedId, tagId = tag.id, isInline = isInline)
                }
                tagDao.insertCrossRefs(refs)
            }

            savedId
        }
    }

    suspend fun toggleChecklistItem(itemId: Long, isChecked: Boolean) {
        noteDao.updateChecklistItemChecked(itemId, isChecked)
    }

    suspend fun setPinned(noteIds: List<Long>, pinned: Boolean) {
        if (noteIds.isEmpty()) return
        noteDao.setPinned(noteIds, pinned, System.currentTimeMillis())
    }

    suspend fun setColor(noteIds: List<Long>, colorId: String) {
        if (noteIds.isEmpty()) return
        noteDao.setColor(noteIds, colorId, System.currentTimeMillis())
    }

    suspend fun setArchived(noteIds: List<Long>, archived: Boolean) {
        if (noteIds.isEmpty()) return
        noteDao.setArchived(noteIds, archived, System.currentTimeMillis())
    }

    suspend fun moveToTrash(noteIds: List<Long>) {
        if (noteIds.isEmpty()) return
        noteDao.moveToTrash(noteIds, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(noteIds: List<Long>) {
        if (noteIds.isEmpty()) return
        noteDao.restoreFromTrash(noteIds, System.currentTimeMillis())
    }

    suspend fun permanentlyDeleteNotes(noteIds: List<Long>) {
        if (noteIds.isEmpty()) return
        val filesToDelete = database.withTransaction {
            val candidateFiles = noteDao.getImageFileNamesForNotes(noteIds)
            noteDao.deleteNotesByIds(noteIds)
            val stillReferenced = noteDao.getAllReferencedImageFileNames().toSet()
            candidateFiles.filter { it !in stillReferenced }
        }
        imageStorage.deleteImages(filesToDelete)
    }

    suspend fun purgeExpiredTrash(nowMillis: Long = System.currentTimeMillis()): Int {
        val cutoff = TrashPolicy.expirationCutoffMillis(nowMillis)
        val expired = noteDao.getExpiredTrashedNotes(cutoff)
        if (expired.isEmpty()) return 0
        permanentlyDeleteNotes(expired.map { it.id })
        return expired.size
    }

    suspend fun updateReminder(noteId: Long, reminderAt: Long?) {
        noteDao.updateReminder(noteId, reminderAt)
    }

    suspend fun getFutureReminderNotes(nowMillis: Long = System.currentTimeMillis()): List<NoteEntity> =
        noteDao.getFutureReminderNotes(nowMillis)

    suspend fun createTag(name: String): Long? {
        val trimmed = name.trim().removePrefix("#").trim()
        if (trimmed.isEmpty()) return null
        return tagDao.getOrCreateTag(trimmed).id
    }

    suspend fun renameTag(tagId: Long, newName: String) {
        val trimmed = newName.trim().removePrefix("#").trim()
        if (trimmed.isEmpty()) return
        tagDao.mergeOrRenameTag(tagId, trimmed)
    }

    suspend fun deleteTag(tagId: Long) {
        tagDao.deleteTag(tagId)
    }

    suspend fun getAllNotesSnapshot(): List<NoteWithDetails> =
        noteDao.getAllNotesSnapshot()
}
