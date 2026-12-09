package com.scclovez.note

import android.app.Application
import com.scclovez.note.domain.reminder.NotificationHelper
import com.scclovez.note.domain.worker.TrashCleanupWorker

class SparkNoteApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createReminderChannel(this)
        TrashCleanupWorker.schedule(this)
    }
}
