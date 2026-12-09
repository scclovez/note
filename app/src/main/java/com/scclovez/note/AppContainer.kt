package com.scclovez.note

import android.content.Context
import androidx.room.Room
import com.scclovez.note.data.local.SparkNoteDatabase
import com.scclovez.note.data.preferences.UserPreferencesRepository
import com.scclovez.note.data.repository.NoteRepository
import com.scclovez.note.data.storage.ImageStorageManager
import com.scclovez.note.domain.BackupManager
import com.scclovez.note.domain.reminder.ReminderScheduler

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: SparkNoteDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            SparkNoteDatabase::class.java,
            "sparknote.db"
        ).build()
    }

    val imageStorageManager: ImageStorageManager by lazy {
        ImageStorageManager(appContext)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext, database.noteDao())
    }

    val noteRepository: NoteRepository by lazy {
        NoteRepository(database, imageStorageManager)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(database, imageStorageManager, reminderScheduler)
    }
}
