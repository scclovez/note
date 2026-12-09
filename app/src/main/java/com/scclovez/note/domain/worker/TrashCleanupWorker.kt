package com.scclovez.note.domain.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.scclovez.note.SparkNoteApplication
import java.util.concurrent.TimeUnit

class TrashCleanupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SparkNoteApplication
        app.container.noteRepository.purgeExpiredTrash()
        return Result.success()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "sparknote_trash_cleanup_periodic"

        fun schedule(context: Context) {
            val workManager = WorkManager.getInstance(context)
            val periodic = PeriodicWorkRequestBuilder<TrashCleanupWorker>(1, TimeUnit.DAYS).build()
            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )

            val immediate = OneTimeWorkRequestBuilder<TrashCleanupWorker>().build()
            workManager.enqueue(immediate)
        }
    }
}
