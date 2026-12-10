package com.scclovez.note.ui.screens.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scclovez.note.R
import com.scclovez.note.domain.TrashPolicy
import com.scclovez.note.ui.components.BentoGlowBackground
import com.scclovez.note.ui.components.EmptyStateKind
import com.scclovez.note.ui.components.GlassSurface
import com.scclovez.note.ui.components.NoteCard
import com.scclovez.note.ui.components.SparkEmptyIllustration
import com.scclovez.note.ui.screens.archive.ArchiveViewModel
import com.scclovez.note.ui.screens.trash.TrashViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    archiveViewModel: ArchiveViewModel,
    trashViewModel: TrashViewModel,
    onOpenNote: (Long) -> Unit
) {
    val archivedNotes by archiveViewModel.notes.collectAsStateWithLifecycle()
    val trashedNotes by trashViewModel.notes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var deleteSingleId by remember { mutableStateOf<Long?>(null) }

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
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.nav_vault),
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedTab == 1 && trashedNotes.isNotEmpty()) {
                            TextButton(onClick = { showEmptyConfirm = true }) {
                                Text(
                                    text = stringResource(R.string.action_empty_trash),
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val tabs = listOf(
                            "${stringResource(R.string.nav_archive)} (${archivedNotes.size})",
                            "${stringResource(R.string.nav_trash)} (${trashedNotes.size})"
                        )
                        tabs.forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size)
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    if (archivedNotes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 32.dp, end = 32.dp, bottom = 96.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                SparkEmptyIllustration(kind = EmptyStateKind.ARCHIVE)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.archive_empty_title),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.archive_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 128.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(archivedNotes, key = { it.note.id }) { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    NoteCard(
                                        noteWithDetails = item,
                                        imageFileResolver = archiveViewModel::resolveImageFile,
                                        isSelected = false,
                                        onClick = { onOpenNote(item.note.id) },
                                        onLongClick = {}
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                archiveViewModel.unarchive(item.note.id)
                                                scope.launch {
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = context.getString(R.string.msg_unarchived),
                                                        actionLabel = context.getString(R.string.action_undo),
                                                        duration = SnackbarDuration.Short
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        archiveViewModel.rearchive(item.note.id)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Filled.Unarchive, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = stringResource(R.string.action_unarchive),
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                archiveViewModel.moveToTrash(item.note.id)
                                                scope.launch {
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = context.getString(R.string.msg_trashed),
                                                        actionLabel = context.getString(R.string.action_undo),
                                                        duration = SnackbarDuration.Short
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        archiveViewModel.restoreFromTrash(item.note.id)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = stringResource(R.string.action_delete),
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    GlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.trash_banner),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    if (trashedNotes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 32.dp, end = 32.dp, bottom = 96.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                SparkEmptyIllustration(kind = EmptyStateKind.TRASH)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.trash_empty_title),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.trash_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(trashedNotes, key = { it.note.id }) { item ->
                                val daysLeft = TrashPolicy.remainingDays(item.note.trashedAt)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    NoteCard(
                                        noteWithDetails = item,
                                        imageFileResolver = trashViewModel::resolveImageFile,
                                        isSelected = false,
                                        onClick = {},
                                        onLongClick = {},
                                        footerExtra = stringResource(R.string.trash_days_left, daysLeft)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                trashViewModel.restore(item.note.id)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(context.getString(R.string.msg_restored))
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = stringResource(R.string.action_restore),
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
                                        }
                                        TextButton(
                                            onClick = { deleteSingleId = item.note.id },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = stringResource(R.string.action_delete_forever),
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            title = { Text(stringResource(R.string.trash_empty_confirm_title)) },
            text = { Text(stringResource(R.string.trash_empty_confirm_message, trashedNotes.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyConfirm = false
                        trashViewModel.emptyTrash()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_empty_trash))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    deleteSingleId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteSingleId = null },
            title = { Text(stringResource(R.string.trash_delete_forever_title)) },
            text = { Text(stringResource(R.string.trash_delete_forever_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteSingleId = null
                        trashViewModel.deleteForever(id)
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.msg_deleted_forever))
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete_forever))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteSingleId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
