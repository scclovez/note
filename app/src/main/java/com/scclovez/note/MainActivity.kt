package com.scclovez.note

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scclovez.note.data.preferences.UserPreferences
import com.scclovez.note.domain.reminder.NotificationHelper
import com.scclovez.note.ui.navigation.IncomingLaunchRequest
import com.scclovez.note.ui.navigation.SparkNoteNavHost
import com.scclovez.note.ui.theme.SparkNoteTheme

class MainActivity : ComponentActivity() {

    private var pendingLaunchRequest by mutableStateOf<IncomingLaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val appContainer = (application as SparkNoteApplication).container

        setContent {
            val prefs by appContainer.preferencesRepository.preferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            SparkNoteTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor
            ) {
                SparkNoteNavHost(
                    container = appContainer,
                    incomingRequest = pendingLaunchRequest,
                    onConsumeIncomingRequest = { pendingLaunchRequest = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val reminderNoteId = intent.getLongExtra(NotificationHelper.EXTRA_NOTE_ID, -1L)
        if (reminderNoteId > 0L) {
            pendingLaunchRequest = IncomingLaunchRequest(
                id = System.currentTimeMillis(),
                noteId = reminderNoteId
            )
            intent.removeExtra(NotificationHelper.EXTRA_NOTE_ID)
            return
        }

        when (intent.action) {
            Intent.ACTION_SEND -> {
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val streamUri = getParcelableUri(intent, Intent.EXTRA_STREAM)
                if (subject != null || text != null || streamUri != null) {
                    pendingLaunchRequest = IncomingLaunchRequest(
                        id = System.currentTimeMillis(),
                        sharedTitle = subject,
                        sharedText = text,
                        sharedImageUris = listOfNotNull(streamUri)
                    )
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val uris = getParcelableUriList(intent, Intent.EXTRA_STREAM)
                if (subject != null || text != null || uris.isNotEmpty()) {
                    pendingLaunchRequest = IncomingLaunchRequest(
                        id = System.currentTimeMillis(),
                        sharedTitle = subject,
                        sharedText = text,
                        sharedImageUris = uris
                    )
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun getParcelableUri(intent: Intent, key: String): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(key, Uri::class.java)
        } else {
            intent.getParcelableExtra(key)
        }
    }

    @Suppress("DEPRECATION")
    private fun getParcelableUriList(intent: Intent, key: String): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(key, Uri::class.java).orEmpty()
        } else {
            intent.getParcelableArrayListExtra<Uri>(key).orEmpty()
        }
    }
}
