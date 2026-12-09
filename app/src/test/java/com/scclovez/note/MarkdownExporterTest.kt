package com.scclovez.note

import com.scclovez.note.data.local.entity.ChecklistItemEntity
import com.scclovez.note.data.local.entity.ImageAttachmentEntity
import com.scclovez.note.data.local.entity.NoteEntity
import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.local.entity.TagEntity
import com.scclovez.note.domain.MarkdownExporter
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownExporterTest {

    @Test
    fun formatsTitleTagsBodyChecklistAndImages() {
        val details = NoteWithDetails(
            note = NoteEntity(
                id = 7L,
                title = "Sprint Plan",
                content = "Focus on #android release",
                updatedAt = 1700000000000L
            ),
            checklistItems = listOf(
                ChecklistItemEntity(id = 1L, noteId = 7L, text = "Write tests", isChecked = true, sortOrder = 0),
                ChecklistItemEntity(id = 2L, noteId = 7L, text = "Build APK", isChecked = false, sortOrder = 1)
            ),
            images = listOf(
                ImageAttachmentEntity(id = 1L, noteId = 7L, fileName = "cover.jpg", sortOrder = 0)
            ),
            tags = listOf(TagEntity(id = 1L, name = "android"))
        )

        val md = MarkdownExporter.formatNote(details)
        assertTrue(md.contains("# Sprint Plan"))
        assertTrue(md.contains("#android"))
        assertTrue(md.contains("Focus on #android release"))
        assertTrue(md.contains("- [x] Write tests"))
        assertTrue(md.contains("- [ ] Build APK"))
        assertTrue(md.contains("![](images/cover.jpg)"))
        assertTrue(MarkdownExporter.suggestedFileName(details).startsWith("7_Sprint_Plan"))
    }
}
