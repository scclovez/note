package com.scclovez.note.ui.screens.editor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.scclovez.note.R
import com.scclovez.note.data.model.NoteColor
import com.scclovez.note.domain.LightMarkdownParser
import com.scclovez.note.domain.NoteEditorVisualTransformation
import com.scclovez.note.ui.components.ColorPickerSheet
import com.scclovez.note.ui.components.FullscreenImageDialog
import com.scclovez.note.ui.components.ReminderPickerDialog
import com.scclovez.note.ui.components.TagPickerSheet
import com.scclovez.note.ui.theme.LocalIsDarkTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    noteId: Long?,
    startWithChecklist: Boolean,
    sharedTitle: String? = null,
    sharedText: String? = null,
    sharedImageUris: List<Uri> = emptyList(),
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = LocalIsDarkTheme.current

    var showColorSheet by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var viewingImageFile by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(noteId, startWithChecklist, sharedTitle, sharedText, sharedImageUris) {
        viewModel.load(noteId, startWithChecklist, sharedTitle, sharedText, sharedImageUris)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.saveOnPauseBlocking()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val exitAndSave = {
        viewModel.saveAndExit { discarded ->
            if (discarded) {
                Toast.makeText(context, context.getString(R.string.msg_empty_discarded), Toast.LENGTH_SHORT).show()
            }
            onBack()
        }
    }

    BackHandler {
        exitAndSave()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 9)
    ) { uris ->
        viewModel.addImagesFromUris(uris)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onCameraCaptureResult(success)
    }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val (_, md) = viewModel.buildCurrentMarkdown()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(md.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, context.getString(R.string.msg_exported_md), Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    context.getString(R.string.msg_export_failed, err.localizedMessage ?: "error"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showReminderDialog = true
        } else {
            Toast.makeText(context, context.getString(R.string.reminder_permission_needed), Toast.LENGTH_LONG).show()
            showReminderDialog = true
        }
    }

    val noteColor = NoteColor.fromId(state.colorId)
    val bgColor = noteColor.containerColor(isDark, MaterialTheme.colorScheme.surface)

    val tagColor = MaterialTheme.colorScheme.primary
    val codeBgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val syntaxMuted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val quoteColor = MaterialTheme.colorScheme.onSurfaceVariant

    val editorVisualTransformation = remember(tagColor, codeBgColor, syntaxMuted, quoteColor) {
        NoteEditorVisualTransformation(tagColor, codeBgColor, syntaxMuted, quoteColor)
    }

    Scaffold(
        containerColor = bgColor,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor),
                navigationIcon = {
                    IconButton(onClick = exitAndSave) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                title = {},
                actions = {
                    IconButton(onClick = viewModel::togglePreviewMode) {
                        Icon(
                            imageVector = if (state.isPreviewMode) Icons.Filled.Edit else Icons.Filled.Visibility,
                            contentDescription = stringResource(
                                if (state.isPreviewMode) R.string.editor_edit_mode else R.string.editor_preview_mode
                            )
                        )
                    }
                    IconButton(viewModel::togglePin) {
                        Icon(
                            imageVector = if (state.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(
                                if (state.isPinned) R.string.action_unpin else R.string.action_pin
                            ),
                            tint = if (state.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!hasPerm) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    showReminderDialog = true
                                }
                            } else {
                                showReminderDialog = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (state.reminderAt != null) {
                                Icons.Filled.NotificationsActive
                            } else {
                                Icons.Filled.NotificationsNone
                            },
                            contentDescription = stringResource(R.string.editor_reminder),
                            tint = if (state.reminderAt != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_share_text)) },
                                onClick = {
                                    showOverflowMenu = false
                                    val (_, md) = viewModel.buildCurrentMarkdown()
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, state.title)
                                        putExtra(Intent.EXTRA_TEXT, md)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, null))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_export_markdown)) },
                                onClick = {
                                    showOverflowMenu = false
                                    val (fileName, _) = viewModel.buildCurrentMarkdown()
                                    exportMarkdownLauncher.launch(fileName)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (state.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                        contentDescription = null
                                    )
                                },
                                text = {
                                    Text(
                                        stringResource(
                                            if (state.isArchived) R.string.action_unarchive else R.string.action_archive
                                        )
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.toggleArchive { archived ->
                                        val msg = if (archived) R.string.msg_archived else R.string.msg_unarchived
                                        Toast.makeText(context, context.getString(msg), Toast.LENGTH_SHORT).show()
                                        onBack()
                                    }
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                                text = { Text(stringResource(R.string.action_delete)) },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.moveToTrash {
                                        Toast.makeText(context, context.getString(R.string.msg_trashed), Toast.LENGTH_SHORT).show()
                                        onBack()
                                    }
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = bgColor,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = stringResource(R.string.editor_add_image_gallery))
                        }
                        IconButton(
                            onClick = {
                                val uri = viewModel.prepareCameraCaptureUri()
                                cameraLauncher.launch(uri)
                            }
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = stringResource(R.string.editor_add_image_camera))
                        }
                        IconButton(onClick = viewModel::enableChecklistSection) {
                            Icon(Icons.Filled.Checklist, contentDescription = stringResource(R.string.editor_move_checklist))
                        }
                        IconButton(onClick = { showColorSheet = true }) {
                            Icon(Icons.Filled.Palette, contentDescription = stringResource(R.string.action_color))
                        }
                        IconButton(onClick = { showTagSheet = true }) {
                            Icon(Icons.Filled.Tag, contentDescription = stringResource(R.string.action_tags))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.insertSnippet("#") }) {
                            Text("#", fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { viewModel.insertSnippet("**bold**") }) {
                            Text("B", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.imageFileNames.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(state.imageFileNames, key = { it }) { fileName ->
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewingImageFile = fileName }
                        ) {
                            AsyncImage(
                                model = viewModel.resolveImageFile(fileName),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(26.dp)
                                    .clickable { viewModel.removeImage(fileName) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.editor_remove_item),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            BasicTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (state.title.isEmpty()) {
                        Text(
                            text = stringResource(R.string.editor_title_hint),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    inner()
                }
            )

            val combinedTags = remember(state.inlineTags, state.manualTags) {
                (state.inlineTags + state.manualTags).distinct()
            }

            if (combinedTags.isNotEmpty() || state.reminderAt != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.reminderAt?.let { millis ->
                        val formatted = remember(millis) {
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
                        }
                        AssistChip(
                            onClick = { showReminderDialog = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(formatted) }
                        )
                    }
                    combinedTags.forEach { tagName ->
                        AssistChip(
                            onClick = { showTagSheet = true },
                            label = { Text("#$tagName") }
                        )
                    }
                }
            }

            if (state.isPreviewMode) {
                val rendered = remember(state.content, tagColor, codeBgColor, quoteColor) {
                    LightMarkdownParser.toRenderedAnnotatedString(
                        source = state.content,
                        tagColor = tagColor,
                        codeBgColor = codeBgColor,
                        quoteColor = quoteColor
                    )
                }
                if (state.content.isBlank()) {
                    Text(
                        text = stringResource(R.string.editor_empty_preview),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = rendered,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                BasicTextField(
                    value = state.content,
                    onValueChange = viewModel::onContentChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    visualTransformation = editorVisualTransformation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp.coerceAtLeast(120.dp)),
                    decorationBox = { inner ->
                        if (state.content.isEmpty()) {
                            Text(
                                text = stringResource(R.string.editor_body_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                        inner()
                    }
                )
            }

            if (state.showChecklistSection || state.checklist.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.editor_checklist_header),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    val completedCount = state.checklist.count { it.isChecked }
                    if (completedCount > 0) {
                        TextButton(onClick = viewModel::toggleHideCompleted) {
                            Text(
                                text = stringResource(
                                    if (state.hideCompletedChecklist) {
                                        R.string.editor_show_checked
                                    } else {
                                        R.string.editor_hide_checked
                                    },
                                    completedCount
                                ),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                val visibleRows = if (state.hideCompletedChecklist) {
                    state.checklist.filter { !it.isChecked }
                } else {
                    state.checklist
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    visibleRows.forEach { row ->
                        val realIndex = state.checklist.indexOfFirst { it.localId == row.localId }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = row.isChecked,
                                onCheckedChange = { viewModel.toggleChecklistChecked(row.localId) }
                            )
                            BasicTextField(
                                value = row.text,
                                onValueChange = { viewModel.updateChecklistText(row.localId, it) },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (row.isChecked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    textDecoration = if (row.isChecked) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    }
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (row.text.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.editor_checklist_item_hint),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (realIndex > 0) {
                                IconButton(
                                    onClick = { viewModel.moveChecklistItem(row.localId, -1) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.ArrowUpward,
                                        contentDescription = stringResource(R.string.editor_move_up),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (realIndex in 0 until state.checklist.lastIndex) {
                                IconButton(
                                    onClick = { viewModel.moveChecklistItem(row.localId, 1) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.ArrowDownward,
                                        contentDescription = stringResource(R.string.editor_move_down),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.removeChecklistItem(row.localId) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.editor_remove_item),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    TextButton(onClick = viewModel::addChecklistItem) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.editor_add_checklist_item))
                    }
                }
            }

            val editedTime = remember(state.updatedAt) {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(state.updatedAt))
            }
            Text(
                text = stringResource(R.string.editor_edited_at, editedTime),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
        }
    }

    if (showColorSheet) {
        ColorPickerSheet(
            selectedColorId = state.colorId,
            onSelectColor = viewModel::setColor,
            onDismiss = { showColorSheet = false }
        )
    }

    if (showTagSheet) {
        TagPickerSheet(
            allTags = allTags,
            inlineTags = state.inlineTags,
            manualTags = state.manualTags,
            onToggleManualTag = viewModel::toggleManualTag,
            onCreateAndAddTag = viewModel::createAndAddTag,
            onDismiss = { showTagSheet = false }
        )
    }

    if (showReminderDialog) {
        ReminderPickerDialog(
            currentReminderAt = state.reminderAt,
            onSetReminder = { millis ->
                showReminderDialog = false
                viewModel.setReminder(millis)
                val label = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(millis))
                Toast.makeText(context, context.getString(R.string.msg_reminder_set, label), Toast.LENGTH_SHORT).show()
            },
            onClearReminder = {
                showReminderDialog = false
                viewModel.clearReminder()
                Toast.makeText(context, context.getString(R.string.msg_reminder_cleared), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showReminderDialog = false }
        )
    }

    viewingImageFile?.let { fileName ->
        FullscreenImageDialog(
            imageFile = viewModel.resolveImageFile(fileName),
            onDelete = {
                viewModel.removeImage(fileName)
                viewingImageFile = null
            },
            onDismiss = { viewingImageFile = null }
        )
    }
}
