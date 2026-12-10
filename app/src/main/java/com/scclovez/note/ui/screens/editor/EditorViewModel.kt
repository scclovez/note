package com.scclovez.note.ui.screens.editor

import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.scclovez.note.AppContainer
import com.scclovez.note.data.local.entity.ChecklistItemEntity
import com.scclovez.note.data.local.entity.ImageAttachmentEntity
import com.scclovez.note.data.local.entity.NoteEntity
import com.scclovez.note.data.local.entity.NoteWithDetails
import com.scclovez.note.data.local.entity.TagEntity
import com.scclovez.note.data.local.entity.TagWithCount
import com.scclovez.note.data.model.NoteColor
import com.scclovez.note.data.preferences.UserPreferencesRepository
import com.scclovez.note.data.repository.DraftChecklistItem
import com.scclovez.note.data.repository.NoteRepository
import com.scclovez.note.data.storage.ImageStorageManager
import com.scclovez.note.domain.HashtagParser
import com.scclovez.note.domain.MarkdownExporter
import com.scclovez.note.domain.MarkdownFormatAction
import com.scclovez.note.domain.MarkdownFormatHelper
import com.scclovez.note.domain.TextHistoryStack
import com.scclovez.note.domain.TextStats
import com.scclovez.note.domain.TextStatsHelper
import com.scclovez.note.domain.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.UUID
import kotlin.math.abs

data class EditorChecklistRow(
    val localId: String = UUID.randomUUID().toString(),
    val text: String = "",
    val isChecked: Boolean = false
)

data class EditorUiState(
    val noteId: Long? = null,
    val title: String = "",
    val contentValue: TextFieldValue = TextFieldValue(""),
    val colorId: String = NoteColor.DEFAULT.id,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val reminderAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val checklist: List<EditorChecklistRow> = emptyList(),
    val showChecklistSection: Boolean = false,
    val hideCompletedChecklist: Boolean = false,
    val sinkCompletedChecklist: Boolean = true,
    val imageFileNames: List<String> = emptyList(),
    val manualTags: Set<String> = emptySet(),
    val inlineTags: Set<String> = emptySet(),
    val activeHashtagQuery: HashtagParser.ActiveHashtagQuery? = null,
    val isPreviewMode: Boolean = false,
    val isLoaded: Boolean = false,
    val isBrandNewNote: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val pendingFocusChecklistId: String? = null
) {
    val content: String get() = contentValue.text

    val stats: TextStats
        get() = TextStatsHelper.compute(
            title = title,
            content = contentValue.text,
            checklistTexts = checklist.map { it.text }
        )

    val hasContent: Boolean
        get() = title.isNotBlank() ||
            contentValue.text.isNotBlank() ||
            checklist.any { it.text.isNotBlank() } ||
            imageFileNames.isNotEmpty()
}

class EditorViewModel(
    private val repository: NoteRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val imageStorage: ImageStorageManager,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val allTags: StateFlow<List<TagWithCount>> = repository.observeTagsWithCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val historyStack = TextHistoryStack<TextFieldValue>(maxSize = 60)
    private var lastSnapshotTimeMillis: Long = 0L

    private var initializedKey: String? = null
    private var pendingCameraFile: File? = null
    private var isDeletedOrDiscarded = false
    private val removedImagesToClean = mutableSetOf<String>()

    fun load(
        noteId: Long?,
        startWithChecklist: Boolean,
        sharedTitle: String? = null,
        sharedText: String? = null,
        sharedImageUris: List<Uri> = emptyList()
    ) {
        val key = "${noteId}_${startWithChecklist}_${sharedText}_${sharedImageUris.size}"
        if (initializedKey == key) return
        initializedKey = key
        isDeletedOrDiscarded = false
        historyStack.reset()

        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val sinkCompleted = prefs.sinkCompletedChecklist

            if (noteId != null && noteId > 0L) {
                val existing = repository.getNoteById(noteId)
                if (existing != null) {
                    val refs = repository.getCrossRefsForNote(noteId)
                    val inlineTagIds = refs.filter { it.isInline }.map { it.tagId }.toSet()
                    val manual = existing.tags.filter { it.id !in inlineTagIds }.map { it.name }.toSet()
                    val inline = HashtagParser.extractTags(existing.note.content).toSet()
                    val bodyVal = TextFieldValue(
                        text = existing.note.content,
                        selection = TextRange(existing.note.content.length)
                    )
                    val loadedChecklist = existing.orderedChecklist.map {
                        EditorChecklistRow(text = it.text, isChecked = it.isChecked)
                    }

                    _uiState.value = EditorUiState(
                        noteId = existing.note.id,
                        title = existing.note.title,
                        contentValue = bodyVal,
                        colorId = existing.note.colorId,
                        isPinned = existing.note.isPinned,
                        isArchived = existing.note.isArchived,
                        isTrashed = existing.note.isTrashed,
                        reminderAt = existing.note.reminderAt,
                        updatedAt = existing.note.updatedAt,
                        checklist = orderChecklist(loadedChecklist, sinkCompleted),
                        showChecklistSection = existing.checklistItems.isNotEmpty(),
                        sinkCompletedChecklist = sinkCompleted,
                        imageFileNames = existing.orderedImages.map { it.fileName },
                        manualTags = manual,
                        inlineTags = inline,
                        isLoaded = true,
                        isBrandNewNote = false
                    )
                    return@launch
                }
            }

            val importedImages = sharedImageUris.mapNotNull { uri ->
                imageStorage.importFromUri(uri)
            }
            val bodyText = sharedText.orEmpty()
            val inline = HashtagParser.extractTags(bodyText).toSet()
            val initialChecklist = if (startWithChecklist) listOf(EditorChecklistRow()) else emptyList()
            val firstChecklistId = initialChecklist.firstOrNull()?.localId

            _uiState.value = EditorUiState(
                noteId = null,
                title = sharedTitle.orEmpty(),
                contentValue = TextFieldValue(bodyText, TextRange(bodyText.length)),
                checklist = initialChecklist,
                showChecklistSection = startWithChecklist,
                sinkCompletedChecklist = sinkCompleted,
                imageFileNames = importedImages,
                inlineTags = inline,
                isLoaded = true,
                isBrandNewNote = sharedText.isNullOrEmpty() && sharedImageUris.isEmpty(),
                pendingFocusChecklistId = if (startWithChecklist) firstChecklistId else null
            )
        }
    }

    fun resolveImageFile(fileName: String): File = imageStorage.getImageFile(fileName)

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onContentValueChange(newValue: TextFieldValue) {
        val current = _uiState.value.contentValue
        if (newValue.text != current.text) {
            val now = System.currentTimeMillis()
            val lenDelta = abs(newValue.text.length - current.lengthCharCount())
            val boundaryTyped = newValue.text.getOrNull((newValue.selection.start - 1).coerceAtLeast(0))
                ?.let { it == ' ' || it == '\n' } == true
            if (now - lastSnapshotTimeMillis > 650L || lenDelta > 1 || boundaryTyped || !historyStack.canUndo) {
                historyStack.push(current)
                lastSnapshotTimeMillis = now
            }
        }
        updateContentState(newValue)
    }

    fun applyFormat(action: MarkdownFormatAction) {
        val current = _uiState.value.contentValue
        historyStack.push(current)
        lastSnapshotTimeMillis = System.currentTimeMillis()
        val result = MarkdownFormatHelper.apply(
            text = current.text,
            selectionStart = current.selection.start,
            selectionEnd = current.selection.end,
            action = action
        )
        updateContentState(
            TextFieldValue(
                text = result.text,
                selection = TextRange(result.selectionStart, result.selectionEnd)
            )
        )
    }

    fun applyHashtagSuggestion(tagName: String) {
        val state = _uiState.value
        val active = state.activeHashtagQuery ?: return
        historyStack.push(state.contentValue)
        lastSnapshotTimeMillis = System.currentTimeMillis()
        val (updatedText, newCursor) = HashtagParser.applyHashtagSuggestion(
            text = state.contentValue.text,
            active = active,
            tagName = tagName
        )
        updateContentState(
            TextFieldValue(
                text = updatedText,
                selection = TextRange(newCursor)
            )
        )
    }

    fun undoContent() {
        val current = _uiState.value.contentValue
        val prev = historyStack.undo(current) ?: return
        updateContentState(prev)
    }

    fun redoContent() {
        val current = _uiState.value.contentValue
        val next = historyStack.redo(current) ?: return
        updateContentState(next)
    }

    private fun updateContentState(value: TextFieldValue) {
        val inline = HashtagParser.extractTags(value.text).toSet()
        val activeTag = if (value.selection.collapsed) {
            HashtagParser.findActiveHashtag(value.text, value.selection.start)
        } else {
            null
        }
        _uiState.update {
            it.copy(
                contentValue = value,
                inlineTags = inline,
                activeHashtagQuery = activeTag,
                canUndo = historyStack.canUndo,
                canRedo = historyStack.canRedo
            )
        }
    }

    private fun TextFieldValue.lengthCharCount(): Int = text.length

    fun togglePreviewMode() {
        _uiState.update { it.copy(isPreviewMode = !it.isPreviewMode, activeHashtagQuery = null) }
    }

    fun togglePin() {
        _uiState.update { it.copy(isPinned = !it.isPinned) }
    }

    fun setColor(color: NoteColor) {
        _uiState.update { it.copy(colorId = color.id) }
    }

    fun toggleManualTag(tagName: String) {
        _uiState.update { state ->
            val next = if (tagName in state.manualTags) state.manualTags - tagName else state.manualTags + tagName
            state.copy(manualTags = next)
        }
    }

    fun createAndAddTag(tagName: String) {
        viewModelScope.launch {
            repository.createTag(tagName)
            _uiState.update { it.copy(manualTags = it.manualTags + tagName) }
        }
    }

    fun enableChecklistSection() {
        _uiState.update { state ->
            val items = if (state.checklist.isEmpty()) listOf(EditorChecklistRow()) else state.checklist
            state.copy(
                showChecklistSection = true,
                checklist = items,
                pendingFocusChecklistId = if (state.checklist.isEmpty()) items.first().localId else null
            )
        }
    }

    fun addChecklistItem() {
        val newRow = EditorChecklistRow()
        _uiState.update { state ->
            val updated = orderChecklist(state.checklist + newRow, state.sinkCompletedChecklist)
            state.copy(
                showChecklistSection = true,
                checklist = updated,
                pendingFocusChecklistId = newRow.localId
            )
        }
    }

    fun insertChecklistItemAfter(localId: String) {
        val newRow = EditorChecklistRow()
        _uiState.update { state ->
            val list = state.checklist.toMutableList()
            val idx = list.indexOfFirst { it.localId == localId }
            if (idx >= 0) {
                list.add(idx + 1, newRow)
            } else {
                list.add(newRow)
            }
            state.copy(
                showChecklistSection = true,
                checklist = list,
                pendingFocusChecklistId = newRow.localId
            )
        }
    }

    fun clearPendingFocusChecklist() {
        _uiState.update { it.copy(pendingFocusChecklistId = null) }
    }

    fun updateChecklistText(localId: String, text: String) {
        _uiState.update { state ->
            state.copy(
                checklist = state.checklist.map {
                    if (it.localId == localId) it.copy(text = text) else it
                }
            )
        }
    }

    fun toggleChecklistChecked(localId: String) {
        _uiState.update { state ->
            val toggled = state.checklist.map {
                if (it.localId == localId) it.copy(isChecked = !it.isChecked) else it
            }
            state.copy(checklist = orderChecklist(toggled, state.sinkCompletedChecklist))
        }
    }

    fun toggleSinkCompleted() {
        val next = !_uiState.value.sinkCompletedChecklist
        _uiState.update { state ->
            state.copy(
                sinkCompletedChecklist = next,
                checklist = orderChecklist(state.checklist, next)
            )
        }
        viewModelScope.launch {
            preferencesRepository.setSinkCompletedChecklist(next)
        }
    }

    private fun orderChecklist(list: List<EditorChecklistRow>, sinkCompleted: Boolean): List<EditorChecklistRow> {
        if (!sinkCompleted) return list
        val unchecked = list.filter { !it.isChecked }
        val checked = list.filter { it.isChecked }
        return unchecked + checked
    }

    fun removeChecklistItem(localId: String) {
        _uiState.update { state ->
            state.copy(checklist = state.checklist.filterNot { it.localId == localId })
        }
    }

    fun moveChecklistItem(localId: String, delta: Int) {
        _uiState.update { state ->
            val list = state.checklist.toMutableList()
            val idx = list.indexOfFirst { it.localId == localId }
            val target = idx + delta
            if (idx in list.indices && target in list.indices) {
                val item = list.removeAt(idx)
                list.add(target, item)
            }
            state.copy(checklist = list)
        }
    }

    fun toggleHideCompleted() {
        _uiState.update { it.copy(hideCompletedChecklist = !it.hideCompletedChecklist) }
    }

    fun addImagesFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = uris.mapNotNull { imageStorage.importFromUri(it) }
            if (added.isNotEmpty()) {
                _uiState.update { it.copy(imageFileNames = it.imageFileNames + added) }
            }
        }
    }

    fun prepareCameraCaptureUri(): Uri {
        val (file, uri) = imageStorage.createCameraTempUri()
        pendingCameraFile = file
        return uri
    }

    fun onCameraCaptureResult(success: Boolean) {
        val file = pendingCameraFile
        pendingCameraFile = null
        if (!success || file == null) {
            file?.delete()
            return
        }
        viewModelScope.launch {
            val savedName = imageStorage.importFromFile(file)
            if (savedName != null) {
                _uiState.update { it.copy(imageFileNames = it.imageFileNames + savedName) }
            }
        }
    }

    fun removeImage(fileName: String) {
        removedImagesToClean += fileName
        _uiState.update { state ->
            state.copy(imageFileNames = state.imageFileNames - fileName)
        }
    }

    fun setReminder(triggerAtMillis: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(reminderAt = triggerAtMillis) }
            val savedId = saveInternal()
            if (savedId != null) {
                reminderScheduler.scheduleReminder(savedId, triggerAtMillis)
            }
        }
    }

    fun clearReminder() {
        viewModelScope.launch {
            val existingId = _uiState.value.noteId
            _uiState.update { it.copy(reminderAt = null) }
            if (existingId != null) {
                reminderScheduler.cancelReminder(existingId)
                repository.updateReminder(existingId, null)
            }
        }
    }

    fun saveAndExit(onSaved: (discardedEmpty: Boolean) -> Unit) {
        viewModelScope.launch {
            if (isDeletedOrDiscarded) {
                onSaved(false)
                return@launch
            }
            val savedId = saveInternal()
            onSaved(savedId == null)
        }
    }

    fun saveOnPauseBlocking() {
        if (isDeletedOrDiscarded) return
        val state = _uiState.value
        if (!state.isLoaded || !state.hasContent) return
        runBlocking {
            saveInternal()
        }
    }

    private suspend fun saveInternal(): Long? {
        val state = _uiState.value
        if (!state.isLoaded) return state.noteId
        if (!state.hasContent) {
            if (state.noteId == null) return null
        }

        val savedId = repository.saveNoteWithDetails(
            noteId = state.noteId,
            title = state.title,
            content = state.contentValue.text,
            colorId = state.colorId,
            isPinned = state.isPinned,
            isArchived = state.isArchived,
            reminderAt = state.reminderAt,
            checklist = state.checklist.map {
                DraftChecklistItem(text = it.text, isChecked = it.isChecked)
            },
            imageFileNames = state.imageFileNames,
            manualTagNames = state.manualTags.toList()
        )

        if (removedImagesToClean.isNotEmpty()) {
            val toDelete = removedImagesToClean.toList()
            removedImagesToClean.clear()
            imageStorage.deleteImages(toDelete)
        }

        _uiState.update { it.copy(noteId = savedId, updatedAt = System.currentTimeMillis()) }
        state.reminderAt?.let { triggerAt ->
            if (triggerAt > System.currentTimeMillis() && !state.isTrashed) {
                reminderScheduler.scheduleReminder(savedId, triggerAt)
            }
        }
        return savedId
    }

    fun toggleArchive(onDone: (archived: Boolean) -> Unit) {
        viewModelScope.launch {
            val savedId = saveInternal() ?: return@launch
            val nextArchived = !_uiState.value.isArchived
            repository.setArchived(listOf(savedId), nextArchived)
            _uiState.update { it.copy(isArchived = nextArchived, isPinned = if (nextArchived) false else it.isPinned) }
            onDone(nextArchived)
        }
    }

    fun moveToTrash(onDone: () -> Unit) {
        viewModelScope.launch {
            val id = _uiState.value.noteId
            isDeletedOrDiscarded = true
            if (id != null && id > 0L) {
                reminderScheduler.cancelReminder(id)
                repository.moveToTrash(listOf(id))
            } else {
                imageStorage.deleteImages(_uiState.value.imageFileNames)
            }
            onDone()
        }
    }

    fun buildCurrentMarkdown(): Pair<String, String> {
        val state = _uiState.value
        val allTagNames = (state.inlineTags + state.manualTags).distinct()
        val details = NoteWithDetails(
            note = NoteEntity(
                id = state.noteId ?: 0L,
                title = state.title,
                content = state.contentValue.text,
                colorId = state.colorId,
                isPinned = state.isPinned,
                isArchived = state.isArchived,
                updatedAt = state.updatedAt
            ),
            checklistItems = state.checklist.filter { it.text.isNotBlank() }.mapIndexed { idx, row ->
                ChecklistItemEntity(text = row.text, isChecked = row.isChecked, sortOrder = idx)
            },
            images = state.imageFileNames.mapIndexed { idx, name ->
                ImageAttachmentEntity(fileName = name, sortOrder = idx)
            },
            tags = allTagNames.map { TagEntity(name = it) }
        )
        return MarkdownExporter.suggestedFileName(details) to MarkdownExporter.formatNote(details)
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EditorViewModel(
                        repository = container.noteRepository,
                        preferencesRepository = container.preferencesRepository,
                        imageStorage = container.imageStorageManager,
                        reminderScheduler = container.reminderScheduler
                    ) as T
                }
            }
    }
}
