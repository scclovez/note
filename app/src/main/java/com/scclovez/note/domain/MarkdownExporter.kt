package com.scclovez.note.domain

import com.scclovez.note.data.local.entity.NoteWithDetails
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object MarkdownExporter {

    private val DATE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

    fun formatNote(noteWithDetails: NoteWithDetails, imagePathPrefix: String = "images/"): String {
        val note = noteWithDetails.note
        val sb = StringBuilder()

        if (note.title.isNotBlank()) {
            sb.append("# ").append(note.title.trim()).append("\n\n")
        }

        if (noteWithDetails.tags.isNotEmpty()) {
            sb.append(noteWithDetails.tags.joinToString(" ") { "#${it.name}" }).append("\n\n")
        }

        if (note.content.isNotBlank()) {
            sb.append(note.content.trimEnd()).append("\n\n")
        }

        val checklist = noteWithDetails.orderedChecklist
        if (checklist.isNotEmpty()) {
            checklist.forEach { item ->
                val mark = if (item.isChecked) "x" else " "
                sb.append("- [").append(mark).append("] ").append(item.text).append('\n')
            }
            sb.append('\n')
        }

        val images = noteWithDetails.orderedImages
        if (images.isNotEmpty()) {
            images.forEach { img ->
                sb.append("![](").append(imagePathPrefix).append(img.fileName).append(")\n")
            }
            sb.append('\n')
        }

        sb.append("---\n")
        sb.append("Updated: ").append(DATE_FORMATTER.format(Instant.ofEpochMilli(note.updatedAt))).append('\n')
        return sb.toString().trimEnd() + "\n"
    }

    fun suggestedFileName(noteWithDetails: NoteWithDetails): String {
        val rawTitle = noteWithDetails.note.title.ifBlank {
            noteWithDetails.note.content.lineSequence().firstOrNull { it.isNotBlank() } ?: "note_${noteWithDetails.note.id}"
        }
        val sanitized = rawTitle
            .trim()
            .take(40)
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .ifBlank { "note_${noteWithDetails.note.id}" }
        return "${noteWithDetails.note.id}_$sanitized.md"
    }
}
