package com.scclovez.note.domain.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.scclovez.note.SparkNoteApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        ) {
            return
        }

        val pendingResult = goAsync()
        val app = context.applicationContext as SparkNoteApplication

        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.reminderScheduler.rescheduleAllActiveReminders()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
