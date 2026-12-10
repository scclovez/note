package com.scclovez.note.ui.screens.settings

import android.net.Uri
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.scclovez.note.AppContainer
import com.scclovez.note.BuildConfig
import com.scclovez.note.R
import com.scclovez.note.data.model.LayoutMode
import com.scclovez.note.data.model.ThemeMode
import com.scclovez.note.data.preferences.UserPreferences
import com.scclovez.note.data.preferences.UserPreferencesRepository
import com.scclovez.note.data.storage.ImageStorageManager
import com.scclovez.note.domain.BackupManager
import com.scclovez.note.ui.components.BentoGlowBackground
import com.scclovez.note.ui.components.GlassSurface
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val backupManager: BackupManager,
    private val imageStorage: ImageStorageManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setLayoutMode(mode: LayoutMode) {
        viewModelScope.launch { preferencesRepository.setLayoutMode(mode) }
    }

    fun setSinkCompletedChecklist(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSinkCompletedChecklist(enabled) }
    }

    suspend fun calculateStorageBytes(): Long = imageStorage.calculateTotalBytes()

    suspend fun exportBackup(resolver: android.content.ContentResolver, uri: Uri): Result<Unit> = runCatching {
        resolver.openOutputStream(uri)?.use { out ->
            backupManager.exportFullBackupZip(out)
        } ?: error("Cannot open output stream")
    }

    suspend fun restoreBackup(resolver: android.content.ContentResolver, uri: Uri): Result<Int> = runCatching {
        resolver.openInputStream(uri)?.use { input ->
            backupManager.importFullBackupZip(input)
        } ?: error("Cannot open input stream")
    }

    suspend fun exportMarkdownZip(resolver: android.content.ContentResolver, uri: Uri): Result<Int> = runCatching {
        resolver.openOutputStream(uri)?.use { out ->
            backupManager.exportAllMarkdownZip(out)
        } ?: error("Cannot open output stream")
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(
                        preferencesRepository = container.preferencesRepository,
                        backupManager = container.backupManager,
                        imageStorage = container.imageStorageManager
                    ) as T
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var storageBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        storageBytes = viewModel.calculateStorageBytes()
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = viewModel.exportBackup(context.contentResolver, uri)
                val msg = res.fold(
                    onSuccess = { context.getString(R.string.msg_backup_success) },
                    onFailure = { context.getString(R.string.msg_backup_failed, it.localizedMessage ?: "error") }
                )
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val restoreZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = viewModel.restoreBackup(context.contentResolver, uri)
                storageBytes = viewModel.calculateStorageBytes()
                val msg = res.fold(
                    onSuccess = { count -> context.getString(R.string.msg_restore_success, count) },
                    onFailure = { context.getString(R.string.msg_backup_failed, it.localizedMessage ?: "error") }
                )
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val exportMdZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = viewModel.exportMarkdownZip(context.contentResolver, uri)
                val msg = res.fold(
                    onSuccess = { context.getString(R.string.msg_exported_md) },
                    onFailure = { context.getString(R.string.msg_export_failed, it.localizedMessage ?: "error") }
                )
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    BentoGlowBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 88.dp)
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 10.dp)
                )

                SectionTitle(stringResource(R.string.settings_appearance))
                GlassSurface(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = stringResource(R.string.settings_theme),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val themeOptions = listOf(
                                ThemeMode.SYSTEM to R.string.settings_theme_system,
                                ThemeMode.LIGHT to R.string.settings_theme_light,
                                ThemeMode.DARK to R.string.settings_theme_dark
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                themeOptions.forEachIndexed { index, (mode, labelRes) ->
                                    SegmentedButton(
                                        selected = prefs.themeMode == mode,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = themeOptions.size)
                                    ) {
                                        Text(stringResource(labelRes), maxLines = 1)
                                    }
                                }
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text(stringResource(R.string.settings_dynamic_color)) },
                                supportingContent = { Text(stringResource(R.string.settings_dynamic_color_desc)) },
                                trailingContent = {
                                    Switch(
                                        checked = prefs.dynamicColor,
                                        onCheckedChange = viewModel::setDynamicColor
                                    )
                                }
                            )
                        }

                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = stringResource(R.string.settings_default_layout),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val layoutOptions = listOf(
                                LayoutMode.STAGGERED_GRID to R.string.settings_layout_grid,
                                LayoutMode.LIST to R.string.settings_layout_list
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                layoutOptions.forEachIndexed { index, (mode, labelRes) ->
                                    SegmentedButton(
                                        selected = prefs.layoutMode == mode,
                                        onClick = { viewModel.setLayoutMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = layoutOptions.size)
                                    ) {
                                        Text(stringResource(labelRes), maxLines = 1)
                                    }
                                }
                            }
                        }

                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text(stringResource(R.string.settings_sink_completed)) },
                            supportingContent = { Text(stringResource(R.string.settings_sink_completed_desc)) },
                            trailingContent = {
                                Switch(
                                    checked = prefs.sinkCompletedChecklist,
                                    onCheckedChange = viewModel::setSinkCompletedChecklist
                                )
                            }
                        )
                    }
                }

                SectionTitle(stringResource(R.string.settings_backup_section))
                val dateStamp = remember {
                    SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                }
                GlassSurface(shape = RoundedCornerShape(22.dp)) {
                    Column {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { Icon(Icons.Filled.Backup, contentDescription = null) },
                            headlineContent = { Text(stringResource(R.string.settings_backup_zip)) },
                            supportingContent = { Text(stringResource(R.string.settings_backup_zip_desc)) },
                            modifier = Modifier.clickable {
                                exportZipLauncher.launch("sparknote_backup_$dateStamp.zip")
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { Icon(Icons.Filled.Restore, contentDescription = null) },
                            headlineContent = { Text(stringResource(R.string.settings_restore_zip)) },
                            supportingContent = { Text(stringResource(R.string.settings_restore_zip_desc)) },
                            modifier = Modifier.clickable {
                                restoreZipLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { Icon(Icons.Filled.Description, contentDescription = null) },
                            headlineContent = { Text(stringResource(R.string.settings_export_md_zip)) },
                            supportingContent = { Text(stringResource(R.string.settings_export_md_zip_desc)) },
                            modifier = Modifier.clickable {
                                exportMdZipLauncher.launch("sparknote_markdown_$dateStamp.zip")
                            }
                        )
                    }
                }

                SectionTitle(stringResource(R.string.settings_about))
                GlassSurface(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val formattedSize = remember(storageBytes) {
                            Formatter.formatShortFileSize(context, storageBytes)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_storage_usage, formattedSize),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}
