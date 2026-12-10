package com.scclovez.note.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scclovez.note.R
import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.model.LayoutMode
import com.scclovez.note.data.model.NoteColor
import com.scclovez.note.data.model.NoteSortOrder
import com.scclovez.note.ui.components.BentoGlowBackground
import com.scclovez.note.ui.components.ColorPickerSheet
import com.scclovez.note.ui.components.EmptyStateKind
import com.scclovez.note.ui.components.GlassSurface
import com.scclovez.note.ui.components.NoteCard
import com.scclovez.note.ui.components.SparkBrandBadge
import com.scclovez.note.ui.components.SparkEmptyIllustration
import com.scclovez.note.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    initialTagFilter: Long?,
    onSelectionModeChange: (Boolean) -> Unit,
    onOpenNote: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current

    var showColorSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterPanel by remember { mutableStateOf(false) }

    LaunchedEffect(initialTagFilter) {
        if (initialTagFilter != null) {
            viewModel.selectTag(initialTagFilter)
        }
    }

    LaunchedEffect(state.isSelectionMode) {
        onSelectionModeChange(state.isSelectionMode)
    }

    BackHandler(enabled = state.isSelectionMode) {
        viewModel.clearSelection()
    }

    val showArchiveUndoSnackbar: (List<Long>) -> Unit = { ids ->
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

    val showTrashUndoSnackbar: (List<Long>) -> Unit = { ids ->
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

    BentoGlowBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (state.isSelectionMode) 16.dp else 88.dp)
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                // Top Header (Selection Mode vs Bento Header)
                if (state.isSelectionMode) {
                    GlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        elevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            IconButton(onClick = viewModel::clearSelection) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                            }
                            Text(
                                text = stringResource(R.string.selected_count, state.selectedNoteIds.size),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.togglePinSelected()
                                }
                            ) {
                                Icon(Icons.Filled.PushPin, contentDescription = stringResource(R.string.action_pin))
                            }
                            IconButton(onClick = { showColorSheet = true }) {
                                Icon(Icons.Filled.Palette, contentDescription = stringResource(R.string.action_color))
                            }
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.archiveSelected(showArchiveUndoSnackbar)
                                }
                            ) {
                                Icon(Icons.Filled.Archive, contentDescription = stringResource(R.string.action_archive))
                            }
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.trashSelected(showTrashUndoSnackbar)
                                }
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Bento Title & Quick Controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SparkBrandBadge()
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(
                                            R.string.home_stats_summary,
                                            state.totalActiveCount,
                                            state.pinnedCount
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (state.openTasksCount > 0) {
                                        Text(
                                            text = "· ${stringResource(R.string.home_stats_tasks, state.openTasksCount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Sort button
                                Box {
                                    GlassHeaderIconButton(
                                        onClick = { showSortMenu = true },
                                        active = state.sortOrder != NoteSortOrder.UPDATED_DESC
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = stringResource(R.string.sort_title),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false }
                                    ) {
                                        val sortOptions = listOf(
                                            NoteSortOrder.UPDATED_DESC to R.string.sort_updated,
                                            NoteSortOrder.CREATED_DESC to R.string.sort_created,
                                            NoteSortOrder.TITLE_ASC to R.string.sort_title_asc,
                                            NoteSortOrder.COLOR to R.string.sort_color
                                        )
                                        sortOptions.forEach { (order, labelRes) ->
                                            DropdownMenuItem(
                                                text = { Text(stringResource(labelRes)) },
                                                trailingIcon = {
                                                    if (state.sortOrder == order) {
                                                        Icon(
                                                            Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    showSortMenu = false
                                                    viewModel.setSortOrder(order)
                                                }
                                            )
                                        }
                                    }
                                }

                                // Filter toggle
                                GlassHeaderIconButton(
                                    onClick = { showFilterPanel = !showFilterPanel },
                                    active = showFilterPanel || state.filterCriteria.isActive
                                ) {
                                    Box {
                                        Icon(
                                            imageVector = Icons.Filled.FilterList,
                                            contentDescription = stringResource(R.string.filter_toggle),
                                            modifier = Modifier.size(19.dp)
                                        )
                                        if (state.filterCriteria.isActive) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                }

                                // Grid/List toggle
                                GlassHeaderIconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleLayoutMode()
                                    },
                                    active = false
                                ) {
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
                                        ),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        // Compact 46dp Glass Search Pill
                        GlassSurface(
                            shape = RoundedCornerShape(23.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (state.searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.search_notes_hint),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            maxLines = 1
                                        )
                                    }
                                    BasicTextField(
                                        value = state.searchQuery,
                                        onValueChange = viewModel::onSearchQueryChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.onSearchQueryChange("") },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.clear_search),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Collapsible Multi-Facet Filter Bento Card
                AnimatedVisibility(
                    visible = showFilterPanel && !state.isSelectionMode,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    GlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                NoteColor.entries.forEach { color ->
                                    val swatch = color.containerColor(isDark, MaterialTheme.colorScheme.surfaceVariant)
                                    val accent = color.accentColor(isDark, MaterialTheme.colorScheme.primary)
                                    val selected = state.filterCriteria.colorId == color.id
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) accent else accent.copy(alpha = 0.35f),
                                                shape = CircleShape
                                            )
                                            .clickable { viewModel.toggleColorFilter(color.id) }
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                if (state.filterCriteria.isActive) {
                                    TextButton(
                                        onClick = viewModel::clearFilters,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.filter_clear),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = state.filterCriteria.onlyChecklist,
                                    onClick = viewModel::toggleChecklistFilter,
                                    leadingIcon = {
                                        Icon(Icons.Filled.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(stringResource(R.string.filter_has_checklist)) }
                                )
                                FilterChip(
                                    selected = state.filterCriteria.onlyImages,
                                    onClick = viewModel::toggleImagesFilter,
                                    leadingIcon = {
                                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(stringResource(R.string.filter_has_images)) }
                                )
                                FilterChip(
                                    selected = state.filterCriteria.onlyReminders,
                                    onClick = viewModel::toggleRemindersFilter,
                                    leadingIcon = {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(stringResource(R.string.filter_has_reminder)) }
                                )
                            }
                        }
                    }
                }

                // Tag Pills Bar
                AnimatedVisibility(visible = state.tags.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = state.selectedTagId == null,
                                onClick = { viewModel.selectTag(null) },
                                shape = RoundedCornerShape(14.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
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
                                shape = RoundedCornerShape(14.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                label = { Text("#${tag.name} · ${tag.noteCount}") }
                            )
                        }
                    }
                }

                // Content Stream
                if (state.isEmpty) {
                    val isFiltered = state.searchQuery.isNotBlank() ||
                        state.selectedTagId != null ||
                        state.filterCriteria.isActive
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 32.dp, end = 32.dp, bottom = 96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SparkEmptyIllustration(
                                kind = if (isFiltered) EmptyStateKind.SEARCH else EmptyStateKind.NOTES
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(
                                    if (isFiltered) R.string.empty_search_title else R.string.empty_notes_title
                                ),
                                style = MaterialTheme.typography.titleLarge,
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
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 128.dp),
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
                                    searchQuery = state.searchQuery,
                                    onClick = {
                                        if (state.isSelectionMode) {
                                            viewModel.toggleNoteSelection(item.note.id)
                                        } else {
                                            onOpenNote(item.note.id)
                                        }
                                    },
                                    onLongClick = { viewModel.toggleNoteSelection(item.note.id) },
                                    onToggleChecklistItem = viewModel::toggleChecklistItem,
                                    modifier = Modifier.animateItem()
                                )
                            }
                            if (state.otherNotes.isNotEmpty()) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    SectionHeader(
                                        text = stringResource(R.string.section_others),
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }

                        items(state.otherNotes, key = { it.note.id }) { item ->
                            NoteCard(
                                noteWithDetails = item,
                                imageFileResolver = viewModel::resolveImageFile,
                                isSelected = item.note.id in state.selectedNoteIds,
                                searchQuery = state.searchQuery,
                                onClick = {
                                    if (state.isSelectionMode) {
                                        viewModel.toggleNoteSelection(item.note.id)
                                    } else {
                                        onOpenNote(item.note.id)
                                    }
                                },
                                onLongClick = { viewModel.toggleNoteSelection(item.note.id) },
                                onToggleChecklistItem = viewModel::toggleChecklistItem,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 128.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (state.pinnedNotes.isNotEmpty()) {
                            item {
                                SectionHeader(text = stringResource(R.string.section_pinned))
                            }
                            items(state.pinnedNotes, key = { it.note.id }) { item ->
                                SwipeableNoteRow(
                                    item = item,
                                    isSelectionMode = state.isSelectionMode,
                                    isSelected = item.note.id in state.selectedNoteIds,
                                    searchQuery = state.searchQuery,
                                    imageFileResolver = viewModel::resolveImageFile,
                                    onClick = {
                                        if (state.isSelectionMode) {
                                            viewModel.toggleNoteSelection(item.note.id)
                                        } else {
                                            onOpenNote(item.note.id)
                                        }
                                    },
                                    onLongClick = { viewModel.toggleNoteSelection(item.note.id) },
                                    onToggleChecklistItem = viewModel::toggleChecklistItem,
                                    onArchive = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.archiveSingle(item.note.id, showArchiveUndoSnackbar)
                                    },
                                    onTrash = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.trashSingle(item.note.id, showTrashUndoSnackbar)
                                    },
                                    modifier = Modifier.animateItem()
                                )
                            }
                            if (state.otherNotes.isNotEmpty()) {
                                item {
                                    SectionHeader(
                                        text = stringResource(R.string.section_others),
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }

                        items(state.otherNotes, key = { it.note.id }) { item ->
                            SwipeableNoteRow(
                                item = item,
                                isSelectionMode = state.isSelectionMode,
                                isSelected = item.note.id in state.selectedNoteIds,
                                searchQuery = state.searchQuery,
                                imageFileResolver = viewModel::resolveImageFile,
                                onClick = {
                                    if (state.isSelectionMode) {
                                        viewModel.toggleNoteSelection(item.note.id)
                                    } else {
                                        onOpenNote(item.note.id)
                                    }
                                },
                                onLongClick = { viewModel.toggleNoteSelection(item.note.id) },
                                onToggleChecklistItem = viewModel::toggleChecklistItem,
                                onArchive = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.archiveSingle(item.note.id, showArchiveUndoSnackbar)
                                },
                                onTrash = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.trashSingle(item.note.id, showTrashUndoSnackbar)
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableNoteRow(
    item: NoteWithDetails,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    searchQuery: String,
    imageFileResolver: (String) -> File,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleChecklistItem: (Long, Boolean) -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isSelectionMode) {
        NoteCard(
            noteWithDetails = item,
            imageFileResolver = imageFileResolver,
            isSelected = isSelected,
            searchQuery = searchQuery,
            onClick = onClick,
            onLongClick = onLongClick,
            onToggleChecklistItem = onToggleChecklistItem,
            modifier = modifier
        )
        return
    }

    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> onArchive()
            SwipeToDismissBoxValue.EndToStart -> onTrash()
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val icon = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Icons.Filled.Archive
                SwipeToDismissBoxValue.EndToStart -> Icons.Filled.Delete
                SwipeToDismissBoxValue.Settled -> null
            }
            val iconTint = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.onPrimaryContainer
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.onErrorContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                SwipeToDismissBoxValue.Settled -> Alignment.Center
            }

            Box(
                contentAlignment = alignment,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(bgColor)
                    .padding(horizontal = 22.dp)
            ) {
                icon?.let {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = iconTint
                    )
                }
            }
        }
    ) {
        NoteCard(
            noteWithDetails = item,
            imageFileResolver = imageFileResolver,
            isSelected = isSelected,
            searchQuery = searchQuery,
            onClick = onClick,
            onLongClick = onLongClick,
            onToggleChecklistItem = onToggleChecklistItem
        )
    }
}

@Composable
private fun GlassHeaderIconButton(
    onClick: () -> Unit,
    active: Boolean,
    content: @Composable () -> Unit
) {
    GlassSurface(
        shape = CircleShape,
        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else null,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
