package com.scclovez.note.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scclovez.note.R
import com.scclovez.note.data.model.LayoutMode
import com.scclovez.note.data.model.NoteColor
import com.scclovez.note.ui.components.ColorPickerSheet
import com.scclovez.note.ui.components.NoteCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    initialTagFilter: Long?,
    onOpenDrawer: () -> Unit,
    onCreateNote: (startWithChecklist: Boolean) -> Unit,
    onOpenNote: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showColorSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialTagFilter) {
        if (initialTagFilter != null) {
            viewModel.selectTag(initialTagFilter)
        }
    }

    BackHandler(enabled = state.isSelectionMode) {
        viewModel.clearSelection()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (state.isSelectionMode) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = viewModel::clearSelection) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                        }
                    },
                    title = {
                        Text(stringResource(R.string.selected_count, state.selectedNoteIds.size))
                    },
                    actions = {
                        IconButton(onClick = viewModel::togglePinSelected) {
                            Icon(Icons.Filled.PushPin, contentDescription = stringResource(R.string.action_pin))
                        }
                        IconButton(onClick = { showColorSheet = true }) {
                            Icon(Icons.Filled.Palette, contentDescription = stringResource(R.string.action_color))
                        }
                        IconButton(
                            onClick = {
                                viewModel.archiveSelected { ids ->
                                    scope.launch {
                                        val msg = if (ids.size == 1) {
                                            context.getString(R.string.msg_archived)
                                        } else {
                                            context.getString(R.string.msg_archived_plural, ids.size)
                                        }
                                        val res = snackbarHostState.showSnackbar(
                                            message = msg,
                                            actionLabel = context.getString(R.string.action_undo),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.unarchiveNotes(ids)
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Archive, contentDescription = stringResource(R.string.action_archive))
                        }
                        IconButton(
                            onClick = {
                                viewModel.trashSelected { ids ->
                                    scope.launch {
                                        val msg = if (ids.size == 1) {
                                            context.getString(R.string.msg_trashed)
                                        } else {
                                            context.getString(R.string.msg_trashed_plural, ids.size)
                                        }
                                        val res = snackbarHostState.showSnackbar(
                                            message = msg,
                                            actionLabel = context.getString(R.string.action_undo),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreFromTrash(ids)
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            if (!state.isSelectionMode) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { onCreateNote(true) },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Checklist,
                            contentDescription = stringResource(R.string.fab_new_checklist)
                        )
                    }
                    FloatingActionButton(
                        onClick = { onCreateNote(false) },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.fab_new_note)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!state.isSelectionMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.nav_menu)
                            )
                        }
                        TextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.search_notes_hint),
                                    maxLines = 1
                                )
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.clear_search)
                                )
                            }
                        }
                        IconButton(onClick = viewModel::toggleLayoutMode) {
                            Icon(
                                imageVector = if (state.layoutMode == LayoutMode.STAGGERED_GRID) {
                                    Icons.AutoMirrored.Filled.ViewList
                                } else {
                                    Icons.Filled.GridView
                                },
                                contentDescription = stringResource(
                                    if (state.layoutMode == LayoutMode.STAGGERED_GRID) {
                                        R.string.layout_list
                                    } else {
                                        R.string.layout_grid
                                    }
                                )
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.tags.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedTagId == null,
                            onClick = { viewModel.selectTag(null) },
                            label = { Text(stringResource(R.string.filter_all)) }
                        )
                    }
                    items(state.tags, key = { it.id }) { tag ->
                        FilterChip(
                            selected = state.selectedTagId == tag.id,
                            onClick = {
                                val next = if (state.selectedTagId == tag.id) null else tag.id
                                viewModel.selectTag(next)
                            },
                            label = { Text("#${tag.name}") }
                        )
                    }
                }
            }

            if (state.isEmpty) {
                val isFiltered = state.searchQuery.isNotBlank() || state.selectedTagId != null
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (isFiltered) Icons.Filled.Search else Icons.AutoMirrored.Filled.NoteAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(
                                if (isFiltered) R.string.empty_search_title else R.string.empty_notes_title
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                if (isFiltered) R.string.empty_search_subtitle else R.string.empty_notes_subtitle
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (state.layoutMode == LayoutMode.STAGGERED_GRID) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (state.pinnedNotes.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            SectionHeader(text = stringResource(R.string.section_pinned))
                        }
                        items(state.pinnedNotes, key = { it.note.id }) { item ->
                            NoteCard(
                                noteWithDetails = item,
                                imageFileResolver = viewModel::resolveImageFile,
                                isSelected = item.note.id in state.selectedNoteIds,
                                onClick = {
                                    if (state.isSelectionMode) {
                                        viewModel.toggleNoteSelection(item.note.id)
                                    } else {
                                        onOpenNote(item.note.id)
                                    }
                                },
                                onLongClick = { viewModel.toggleNoteSelection(item.note.id) },
                                onToggleChecklistItem = viewModel::toggleChecklistItem
                            )
                        }
                        if (state.otherNotes.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                SectionHeader(
                                    text = stringResource(R.string.section_others),
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }

                    items(state.otherNotes, key = { it.note.id }) { item ->
                        NoteCard(
                            noteWithDetails = item,
                            imageFileResolver = viewModel::resolveImageFile,
                            isSelected = item.note.id in state.selectedNoteIds,
                            onClick = {
                                if (state.isSelectionMode) {
                                    viewModel.toggleNoteSelection(item.note.id)
                                } else {
                                    onOpenNote(item.note.id)
                                }
                            },
                            onLongClick = { viewModel.toggleNoteSelection(item.note.id) },
                            onToggleChecklistItem = viewModel::toggleChecklistItem
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (state.pinnedNotes.isNotEmpty()) {
                        item {
                            SectionHeader(text = stringResource(R.string.section_pinned))
                        }
                        items(state.pinnedNotes, key = { it.note.id }) { item ->
                            NoteCard(
                                noteWithDetails = item,
                                imageFileResolver = viewModel::resolveImageFile,
                                isSelected = item.note.id in state.selectedNoteIds,
                                onClick = {
                                    if (state.isSelectionMode) {
                                        viewModel.toggleNoteSelection(item.note.id)
                                    } else {
                                        onOpenNote(item.note.id)
                                    }
                                },
                                onLongClick = { viewModel.toggleNoteSelection(item.note.id) },
                                onToggleChecklistItem = viewModel::toggleChecklistItem
                            )
                        }
                        if (state.otherNotes.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    text = stringResource(R.string.section_others),
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }

                    items(state.otherNotes, key = { it.note.id }) { item ->
                        NoteCard(
                            noteWithDetails = item,
                            imageFileResolver = viewModel::resolveImageFile,
                            isSelected = item.note.id in state.selectedNoteIds,
                            onClick = {
                                if (state.isSelectionMode) {
                                    viewModel.toggleNoteSelection(item.note.id)
                                } else {
                                    onOpenNote(item.note.id)
                                }
                            },
                            onLongClick = { viewModel.toggleNoteSelection(item.note.id) },
                            onToggleChecklistItem = viewModel::toggleChecklistItem
                        )
                    }
                }
            }
        }
    }

    if (showColorSheet) {
        ColorPickerSheet(
            selectedColorId = NoteColor.DEFAULT.id,
            onSelectColor = viewModel::setSelectedColor,
            onDismiss = { showColorSheet = false }
        )
    }
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}
