package com.scclovez.note.domain

import androidx.room.withTransaction
import com.scclovez.note.data.local.SparkNoteDatabase
import com.scclovez.note.data.local.entity.ChecklistItemEntity
import com.scclovez.note.data.local.entity.ImageAttachmentEntity
import com.scclovez.note.data.local.entity.NoteEntity
import com.scclovez.note.data.local.entity.NoteTagCrossRef
import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.local.entity.TagEntity
import com.scclovez.note.data.storage.ImageStorageManager
import com.scclovez.note.domain.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupSerializer {
    val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun buildBackupPayload(
        notes: List<NoteWithDetails>,
        tags: List<TagEntity>,
        crossRefsByNote: Map<Long, List<NoteTagCrossRef>>,
        exportedAt: Long = System.currentTimeMillis()
    ): SparkNoteBackup {
        val backupNotes = notes.map { item ->
            val inlineByTagId = crossRefsByNote[item.note.id].orEmpty().associate { it.tagId to it.isInline }
            BackupNote(
                title = item.note.title,
                content = item.note.content,
                colorId = item.note.colorId,
                isPinned = item.note.isPinned,
                isArchived = item.note.isArchived,
                isTrashed = item.note.isTrashed,
                trashedAt = item.note.trashedAt,
                reminderAt = item.note.reminderAt,
                createdAt = item.note.createdAt,
                updatedAt = item.note.updatedAt,
                checklistItems = item.orderedChecklist.map {
                    BackupChecklistItem(
                        text = it.text,
                        isChecked = it.isChecked,
                        sortOrder = it.sortOrder
                    )
                },
                images = item.orderedImages.map {
                    BackupImage(
                        fileName = it.fileName,
                        sortOrder = it.sortOrder,
                        createdAt = it.createdAt
                    )
                },
                tags = item.tags.map { tag ->
                    BackupTagRef(
                        name = tag.name,
                        isInline = inlineByTagId[tag.id] ?: false
                    )
                }
            )
        }
        val backupTags = tags.map { BackupTag(name = it.name, createdAt = it.createdAt) }
        return SparkNoteBackup(
            schemaVersion = 1,
            exportedAt = exportedAt,
            notes = backupNotes,
            tags = backupTags
        )
    }

    fun writeBackupZip(
        outputStream: OutputStream,
        backup: SparkNoteBackup,
        imageFiles: Map<String, ByteArray>
    ) {
        ZipOutputStream(outputStream).use { zip ->
            zip.putNextEntry(ZipEntry("backup.json"))
            val jsonBytes = json.encodeToString(SparkNoteBackup.serializer(), backup).toByteArray(Charsets.UTF_8)
            zip.write(jsonBytes)
            zip.closeEntry()

            imageFiles.forEach { (fileName, bytes) ->
                zip.putNextEntry(ZipEntry("images/$fileName"))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    data class ParsedBackupZip(
        val backup: SparkNoteBackup,
        val images: Map<String, ByteArray>
    )

    fun readBackupZip(inputStream: InputStream): ParsedBackupZip {
        var backupJson: String? = null
        val images = linkedMapOf<String, ByteArray>()

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val bytes = readEntryBytes(zip)
                    when {
                        entry.name == "backup.json" -> {
                            backupJson = bytes.toString(Charsets.UTF_8)
                        }
                        entry.name.startsWith("images/") -> {
                            val name = File(entry.name).name
                            if (name.isNotBlank()) {
                                images[name] = bytes
                            }
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val rawJson = backupJson ?: throw IllegalArgumentException("Missing backup.json in archive")
        val parsed = json.decodeFromString(SparkNoteBackup.serializer(), rawJson)
        return ParsedBackupZip(backup = parsed, images = images)
    }

    private fun readEntryBytes(zip: ZipInputStream): ByteArray {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val count = zip.read(chunk)
            if (count <= 0) break
            buffer.write(chunk, 0, count)
        }
        return buffer.toByteArray()
    }
}

class BackupManager(
    private val database: SparkNoteDatabase,
    private val imageStorage: ImageStorageManager,
    private val reminderScheduler: ReminderScheduler
) {
    private val noteDao = database.noteDao()
    private val tagDao = database.tagDao()

    suspend fun exportFullBackupZip(outputStream: OutputStream) = withContext(Dispatchers.IO) {
        val notes = noteDao.getAllNotesSnapshot()
        val tags = tagDao.getAllTags()
        val crossRefs = notes.associate { it.note.id to tagDao.getCrossRefsForNote(it.note.id) }
        val payload = BackupSerializer.buildBackupPayload(notes, tags, crossRefs)

        val imageMap = linkedMapOf<String, ByteArray>()
        notes.flatMap { it.images }
            .map { it.fileName }
            .distinct()
            .forEach { fileName ->
                val file = imageStorage.getImageFile(fileName)
                if (file.exists()) {
                    imageMap[fileName] = file.readBytes()
                }
            }

        BackupSerializer.writeBackupZip(outputStream, payload, imageMap)
    }

    suspend fun importFullBackupZip(inputStream: InputStream): Int = withContext(Dispatchers.IO) {
        val parsed = BackupSerializer.readBackupZip(inputStream)
        val restoredImageNameMap = mutableMapOf<String, String>()

        parsed.images.forEach { (originalName, bytes) ->
            val savedName = imageStorage.saveRawStream(originalName, ByteArrayInputStream(bytes))
            restoredImageNameMap[originalName] = savedName
        }

        val now = System.currentTimeMillis()
        val insertedReminders = mutableListOf<NoteEntity>()

        database.withTransaction {
            parsed.backup.tags.forEach { tag ->
                tagDao.getOrCreateTag(tag.name)
            }

            parsed.backup.notes.forEach { bNote ->
                val validReminder = bNote.reminderAt?.takeIf { it > now && !bNote.isTrashed }
                val noteEntity = NoteEntity(
                    title = bNote.title,
                    content = bNote.content,
                    colorId = bNote.colorId,
                    isPinned = bNote.isPinned,
                    isArchived = bNote.isArchived,
                    isTrashed = bNote.isTrashed,
                    trashedAt = bNote.trashedAt,
                    reminderAt = validReminder,
                    createdAt = bNote.createdAt,
                    updatedAt = bNote.updatedAt
                )
                val newNoteId = noteDao.insertNote(noteEntity)
                if (validReminder != null) {
                    insertedReminders += noteEntity.copy(id = newNoteId)
                }

                if (bNote.checklistItems.isNotEmpty()) {
                    noteDao.insertChecklistItems(
                        bNote.checklistItems.map { item ->
                            ChecklistItemEntity(
                                noteId = newNoteId,
                                text = item.text,
                                isChecked = item.isChecked,
                                sortOrder = item.sortOrder
                            )
                        }
                    )
                }

                val mappedImages = bNote.images.mapNotNull { img ->
                    val actualName = restoredImageNameMap[img.fileName] ?: return@mapNotNull null
                    ImageAttachmentEntity(
                        noteId = newNoteId,
                        fileName = actualName,
                        sortOrder = img.sortOrder,
                        createdAt = img.createdAt
                    )
                }
                if (mappedImages.isNotEmpty()) {
                    noteDao.insertImages(mappedImages)
                }

                val refs = bNote.tags.map { tagRef ->
                    val tag = tagDao.getOrCreateTag(tagRef.name)
                    NoteTagCrossRef(noteId = newNoteId, tagId = tag.id, isInline = tagRef.isInline)
                }
                if (refs.isNotEmpty()) {
                    tagDao.insertCrossRefs(refs)
                }
            }
        }

        insertedReminders.forEach { note ->
            note.reminderAt?.let { reminderScheduler.scheduleReminder(note.id, it) }
        }

        parsed.backup.notes.size
    }

    suspend fun exportAllMarkdownZip(outputStream: OutputStream): Int = withContext(Dispatchers.IO) {
        val notes = noteDao.getAllNotesSnapshot().filter { !it.note.isTrashed }
        val referencedImages = mutableSetOf<String>()

        ZipOutputStream(outputStream).use { zip ->
            notes.forEach { note ->
                val mdFileName = MarkdownExporter.suggestedFileName(note)
                val mdContent = MarkdownExporter.formatNote(note, imagePathPrefix = "images/")
                zip.putNextEntry(ZipEntry(mdFileName))
                zip.write(mdContent.toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                note.orderedImages.forEach { referencedImages += it.fileName }
            }

            referencedImages.forEach { fileName ->
                val file = imageStorage.getImageFile(fileName)
                if (file.exists()) {
                    zip.putNextEntry(ZipEntry("images/$fileName"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
        notes.size
    }
}
