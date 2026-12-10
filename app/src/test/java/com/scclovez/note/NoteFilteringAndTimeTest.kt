package com.scclovez.note

import com.scclovez.note.data.local.entity.ChecklistItemEntity
import com.scclovez.note.data.local.entity.ImageAttachmentEntity
import com.scclovez.note.data.local.entity.NoteEntity
import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.model.NoteSortOrder
import com.scclovez.note.domain.NoteFilterCriteria
import com.scclovez.note.domain.NoteQueryProcessor
import com.scclovez.note.domain.RelativeTimeBucket
import com.scclovez.note.domain.RelativeTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class NoteFilteringAndTimeTest {

    private fun sampleNote(
        id: Long,
        title: String,
        colorId: String = "DEFAULT",
        isPinned: Boolean = false,
        createdAt: Long = id * 1000L,
        updatedAt: Long = id * 1000L,
        hasChecklist: Boolean = false,
        hasImage: Boolean = false,
        reminderAt: Long? = null
    ) = NoteWithDetails(
        note = NoteEntity(
            id = id,
            title = title,
            colorId = colorId,
            isPinned = isPinned,
            createdAt = createdAt,
            updatedAt = updatedAt,
            reminderAt = reminderAt
        ),
        checklistItems = if (hasChecklist) listOf(ChecklistItemEntity(noteId = id, text = "Task")) else emptyList(),
        images = if (hasImage) listOf(ImageAttachmentEntity(noteId = id, fileName = "a.jpg")) else emptyList()
    )

    @Test
    fun filtersByColorAndFacetsWhilePreservingPinnedFirst() {
        val n1 = sampleNote(1, "Beta", colorId = "SKY", isPinned = false, hasChecklist = true, updatedAt = 5000L)
        val n2 = sampleNote(2, "Alpha", colorId = "SKY", isPinned = true, hasChecklist = true, updatedAt = 1000L)
        val n3 = sampleNote(3, "Gamma", colorId = "CORAL", isPinned = false, hasImage = true, updatedAt = 9000L)

        val result = NoteQueryProcessor.filterAndSort(
            notes = listOf(n1, n2, n3),
            criteria = NoteFilterCriteria(colorId = "SKY", onlyChecklist = true),
            sortOrder = NoteSortOrder.UPDATED_DESC
        )
        assertEquals(listOf(2L, 1L), result.map { it.note.id })
    }

    @Test
    fun sortsByTitleAscendingWithPinnedFirst() {
        val n1 = sampleNote(1, "Zebra", isPinned = true)
        val n2 = sampleNote(2, "Banana", isPinned = false)
        val n3 = sampleNote(3, "Apple", isPinned = false)

        val result = NoteQueryProcessor.filterAndSort(
            notes = listOf(n1, n2, n3),
            criteria = NoteFilterCriteria(),
            sortOrder = NoteSortOrder.TITLE_ASC
        )
        assertEquals(listOf(1L, 3L, 2L), result.map { it.note.id })
    }

    @Test
    fun computesRelativeTimeBucketsAccurately() {
        val zone = ZoneId.of("UTC")
        val now = LocalDateTime.of(2026, 12, 10, 15, 0).atZone(zone).toInstant().toEpochMilli()

        assertEquals(RelativeTimeBucket.JustNow, RelativeTimeCalculator.compute(now - 20_000L, now, zone))
        assertEquals(RelativeTimeBucket.MinutesAgo(15), RelativeTimeCalculator.compute(now - 15 * 60_000L, now, zone))
        assertEquals(RelativeTimeBucket.HoursAgo(3), RelativeTimeCalculator.compute(now - 3 * 3_600_000L, now, zone))

        val yesterday = LocalDateTime.of(2026, 12, 9, 20, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(RelativeTimeBucket.Yesterday, RelativeTimeCalculator.compute(yesterday, now, zone))

        val olderSameYear = LocalDateTime.of(2026, 5, 4, 10, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(RelativeTimeBucket.SameYearDate(5, 4), RelativeTimeCalculator.compute(olderSameYear, now, zone))

        val lastYear = LocalDateTime.of(2025, 11, 20, 10, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(RelativeTimeBucket.OlderDate(2025, 11, 20), RelativeTimeCalculator.compute(lastYear, now, zone))
    }
}
