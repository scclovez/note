package com.scclovez.note.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.scclovez.note.AppContainer
import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.local.entity.TagWithCount
import com.scclovez.note.data.model.LayoutMode
import com.scclovez.note.data.model.NoteColor
import com.scclovez.note.data.preferences.UserPreferences
import com.scclovez.note.data.repository.NoteRepository
import com.scclovez.note.data.storage.ImageStorageManager
import com.scclovez.note.domain.reminder.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class HomeUiState(
    val searchQuery: String = "",
    val selectedTagId: Long? = null,
    val selectedNoteIds: Set<Long> = emptySet(),
    val layoutMode: LayoutMode = LayoutMode.STAGGERED_GRID,
    val pinnedNotes: List<NoteWithDetails> = emptyList(),
    val otherNotes: List<NoteWithDetails> = emptyList(),
    val tags: List<TagWithCount> = emptyList()
) {
    val isSelectionMode: Boolean get() = selectedNoteIds.isNotEmpty()
    val isEmpty: Boolean get() = pinnedNotes.isEmpty() && otherNotes.isEmpty()
}

class HomeViewModel(
    private val repository: NoteRepository,
    private val preferencesRepository: com.scclovez.note.data.preferences.UserPreferencesRepository,
    private val imageStorage: ImageStorageManager,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedTagId = MutableStateFlow<Long?>(null)
    private val selectedNoteIds = MutableStateFlow<Set<Long>>(emptySet())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val notesFlow = combine(searchQuery, selectedTagId) { q, tagId -> q to tagId }
        .flatMapLatest { (q, tagId) -> repository.observeActiveNotes(q, tagId) }

    val uiState: StateFlow<HomeUiState> = combine(
        searchQuery,
        selectedTagId,
        selectedNoteIds,
        notesFlow,
        repository.observeTagsWithCounts(),
        preferencesRepository.preferences
    ) { values ->
        val query = values[0] as String
        val tagId = values[1] as Long?
        @Suppress("UNCHECKED_CAST")
        val selected = values[2] as Set<Long>
        @Suppress("UNCHECKED_CAST")
        val notes = values[3] as List<NoteWithDetails>
        @Suppress("UNCHECKED_CAST")
        val tags = values[4] as List<TagWithCount>
        val prefs = values[5] as UserPreferences

        val pinned = notes.filter { it.note.isPinned }
        val others = notes.filter { !it.note.isPinned }

        HomeUiState(
            searchQuery = query,
            selectedTagId = tagId,
            selectedNoteIds = selected,
            layoutMode = prefs.layoutMode,
            pinnedNotes = pinned,
            otherNotes = others,
            tags = tags
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun resolveImageFile(fileName: String): File = imageStorage.getImageFile(fileName)

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun selectTag(tagId: Long?) {
        selectedTagId.value = tagId
    }

    fun toggleLayoutMode() {
        val current = uiState.value.layoutMode
        val next = if (current == LayoutMode.STAGGERED_GRID) LayoutMode.LIST else LayoutMode.STAGGERED_GRID
        viewModelScope.launch {
            preferencesRepository.setLayoutMode(next)
        }
    }

    fun toggleNoteSelection(noteId: Long) {
        selectedNoteIds.update { current ->
            if (noteId in current) current - noteId else current + noteId
        }
    }

    fun clearSelection() {
        selectedNoteIds.value = emptySet()
    }

    fun toggleChecklistItem(itemId: Long, isChecked: Boolean) {
        viewModelScope.launch {
            repository.toggleChecklistItem(itemId, isChecked)
        }
    }

    fun togglePinSelected() {
        val ids = selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        val allNotes = uiState.value.pinnedNotes + uiState.value.otherNotes
        val anyUnpinned = allNotes.filter { it.note.id in ids }.any { !it.note.isPinned }
        viewModelScope.launch {
            repository.setPinned(ids, anyUnpinned)
            clearSelection()
        }
    }

    fun setSelectedColor(color: NoteColor) {
        val ids = selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setColor(ids, color.id)
            clearSelection()
        }
    }

    fun archiveSelected(onCompleted: (List<Long>) -> Unit) {
        val ids = selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setArchived(ids, true)
            clearSelection()
            onCompleted(ids)
        }
    }

    fun unarchiveNotes(ids: List<Long>) {
        viewModelScope.launch {
            repository.setArchived(ids, false)
        }
    }

    fun trashSelected(onCompleted: (List<Long>) -> Unit) {
        val ids = selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { reminderScheduler.cancelReminder(it) }
            repository.moveToTrash(ids)
            clearSelection()
            onCompleted(ids)
        }
    }

    fun restoreFromTrash(ids: List<Long>) {
        viewModelScope.launch {
            repository.restoreFromTrash(ids)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(
                        repository = container.noteRepository,
                        preferencesRepository = container.preferencesRepository,
                        imageStorage = container.imageStorageManager,
                        reminderScheduler = container.reminderScheduler
                    ) as T
                }
            }
    }
}
