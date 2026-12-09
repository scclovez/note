package com.scclovez.note

import com.scclovez.note.data.local.entity.ChecklistItemEntity
import com.scclovez.note.data.local.entity.ImageAttachmentEntity
import com.scclovez.note.data.local.entity.NoteEntity
import com.scclovez.note.data.local.entity.NoteTagCrossRef
import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.local.entity.TagEntity
import com.scclovez.note.domain.BackupSerializer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class BackupSerializationTest {

    @Test
    fun backupZipRoundTripPreservesNotesChecklistTagsAndImages() {
        val tag = TagEntity(id = 10L, name = "travel", createdAt = 1000L)
        val noteWithDetails = NoteWithDetails(
            note = NoteEntity(
                id = 1L,
                title = "Kyoto Trip",
                content = "Visit shrines #travel",
                colorId = "SKY",
                isPinned = true,
                createdAt = 2000L,
                updatedAt = 3000L
            ),
            checklistItems = listOf(
                ChecklistItemEntity(id = 5L, noteId = 1L, text = "Book JR pass", isChecked = false, sortOrder = 0)
            ),
            images = listOf(
                ImageAttachmentEntity(id = 8L, noteId = 1L, fileName = "kyoto.jpg", sortOrder = 0, createdAt = 2500L)
            ),
            tags = listOf(tag)
        )

        val payload = BackupSerializer.buildBackupPayload(
            notes = listOf(noteWithDetails),
            tags = listOf(tag),
            crossRefsByNote = mapOf(1L to listOf(NoteTagCrossRef(noteId = 1L, tagId = 10L, isInline = true))),
            exportedAt = 9999L
        )

        val fakeImageBytes = byteArrayOf(1, 2, 3, 4, 5)
        val out = ByteArrayOutputStream()
        BackupSerializer.writeBackupZip(out, payload, mapOf("kyoto.jpg" to fakeImageBytes))

        val parsed = BackupSerializer.readBackupZip(ByteArrayInputStream(out.toByteArray()))
        assertEquals(1, parsed.backup.schemaVersion)
        assertEquals(1, parsed.backup.notes.size)
        assertEquals("Kyoto Trip", parsed.backup.notes[0].title)
        assertEquals("SKY", parsed.backup.notes[0].colorId)
        assertEquals(1, parsed.backup.notes[0].checklistItems.size)
        assertEquals("Book JR pass", parsed.backup.notes[0].checklistItems[0].text)
        assertEquals(1, parsed.backup.notes[0].tags.size)
        assertEquals(true, parsed.backup.notes[0].tags[0].isInline)
        assertArrayEquals(fakeImageBytes, parsed.images["kyoto.jpg"])
    }
}
