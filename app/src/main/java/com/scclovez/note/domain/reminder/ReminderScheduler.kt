package com.scclovez.note.domain.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.scclovez.note.data.local.dao.NoteDao

class ReminderScheduler(
    private val context: Context,
    private val noteDao: NoteDao
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleReminder(noteId: Long, triggerAtMillis: Long) {
        if (noteId <= 0L) return
        if (triggerAtMillis <= System.currentTimeMillis()) return

        val pendingIntent = buildAlarmPendingIntent(noteId)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminder(noteId: Long) {
        if (noteId <= 0L) return
        val pendingIntent = buildAlarmPendingIntent(noteId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    suspend fun rescheduleAllActiveReminders() {
        val now = System.currentTimeMillis()
        val futureNotes = noteDao.getFutureReminderNotes(now)
        futureNotes.forEach { note ->
            note.reminderAt?.let { triggerAt ->
                scheduleReminder(note.id, triggerAt)
            }
        }
    }

    private fun buildAlarmPendingIntent(noteId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(NotificationHelper.EXTRA_NOTE_ID, noteId)
        }
        return PendingIntent.getBroadcast(
            context,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.scclovez.note.ACTION_TRIGGER_REMINDER"
    }
}
