package com.scclovez.note.domain.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.scclovez.note.SparkNoteApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val noteId = intent?.getLongExtra(NotificationHelper.EXTRA_NOTE_ID, -1L) ?: -1L
        if (noteId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as SparkNoteApplication

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val noteWithDetails = app.container.noteRepository.getNoteById(noteId)
                if (noteWithDetails != null && !noteWithDetails.note.isTrashed) {
                    val bodyPreview = noteWithDetails.note.content.ifBlank {
                        noteWithDetails.orderedChecklist.joinToString(" · ") { it.text }
                    }
                    NotificationHelper.showReminderNotification(
                        context = context,
                        noteId = noteId,
                        title = noteWithDetails.note.title,
                        body = bodyPreview
                    )
                    app.container.noteRepository.updateReminder(noteId, null)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
