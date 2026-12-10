package com.scclovez.note.domain

import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.model.NoteColor
import com.scclovez.note.data.model.NoteSortOrder
import java.time.Instant
import java.time.ZoneId

data class NoteFilterCriteria(
    val colorId: String? = null,
    val onlyChecklist: Boolean = false,
    val onlyImages: Boolean = false,
    val onlyReminders: Boolean = false
) {
    val isActive: Boolean
        get() = colorId != null || onlyChecklist || onlyImages || onlyReminders

    val activeCount: Int
        get() = listOf(colorId != null, onlyChecklist, onlyImages, onlyReminders).count { it }
}

object NoteQueryProcessor {

    fun filterAndSort(
        notes: List<NoteWithDetails>,
        criteria: NoteFilterCriteria,
        sortOrder: NoteSortOrder
    ): List<NoteWithDetails> {
        val filtered = if (!criteria.isActive) {
            notes
        } else {
            notes.filter { item ->
                val matchesColor = criteria.colorId == null || item.note.colorId == criteria.colorId
                val matchesChecklist = !criteria.onlyChecklist || item.checklistItems.isNotEmpty()
                val matchesImages = !criteria.onlyImages || item.images.isNotEmpty()
                val matchesReminders = !criteria.onlyReminders || item.note.reminderAt != null
                matchesColor && matchesChecklist && matchesImages && matchesReminders
            }
        }

        val comparator = when (sortOrder) {
            NoteSortOrder.UPDATED_DESC -> compareByDescending<NoteWithDetails> { it.note.isPinned }
                .thenByDescending { it.note.updatedAt }
            NoteSortOrder.CREATED_DESC -> compareByDescending<NoteWithDetails> { it.note.isPinned }
                .thenByDescending { it.note.createdAt }
            NoteSortOrder.TITLE_ASC -> compareByDescending<NoteWithDetails> { it.note.isPinned }
                .thenBy {
                    it.note.title.ifBlank { it.note.content.lineSequence().firstOrNull().orEmpty() }.lowercase()
                }
                .thenByDescending { it.note.updatedAt }
            NoteSortOrder.COLOR -> compareByDescending<NoteWithDetails> { it.note.isPinned }
                .thenBy { NoteColor.fromId(it.note.colorId).ordinal }
                .thenByDescending { it.note.updatedAt }
        }

        return filtered.sortedWith(comparator)
    }
}

sealed interface RelativeTimeBucket {
    data object JustNow : RelativeTimeBucket
    data class MinutesAgo(val minutes: Int) : RelativeTimeBucket
    data class HoursAgo(val hours: Int) : RelativeTimeBucket
    data object Yesterday : RelativeTimeBucket
    data class SameYearDate(val month: Int, val day: Int) : RelativeTimeBucket
    data class OlderDate(val year: Int, val month: Int, val day: Int) : RelativeTimeBucket
}

object RelativeTimeCalculator {

    fun compute(
        timestampMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): RelativeTimeBucket {
        val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
        val minuteMillis = 60_000L
        val hourMillis = 3_600_000L

        if (diff < minuteMillis) return RelativeTimeBucket.JustNow
        if (diff < hourMillis) return RelativeTimeBucket.MinutesAgo((diff / minuteMillis).toInt().coerceAtLeast(1))

        val targetDateTime = Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
        val nowDateTime = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val targetDate = targetDateTime.toLocalDate()
        val nowDate = nowDateTime.toLocalDate()

        if (targetDate == nowDate) {
            return RelativeTimeBucket.HoursAgo((diff / hourMillis).toInt().coerceAtLeast(1))
        }
        if (targetDate == nowDate.minusDays(1)) {
            return RelativeTimeBucket.Yesterday
        }
        if (targetDate.year == nowDate.year) {
            return RelativeTimeBucket.SameYearDate(targetDate.monthValue, targetDate.dayOfMonth)
        }
        return RelativeTimeBucket.OlderDate(targetDate.year, targetDate.monthValue, targetDate.dayOfMonth)
    }
}
