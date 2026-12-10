package com.scclovez.note.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.scclovez.note.AppContainer
import com.scclovez.note.ui.components.FloatingGlassDock
import com.scclovez.note.ui.screens.archive.ArchiveViewModel
import com.scclovez.note.ui.screens.editor.EditorScreen
import com.scclovez.note.ui.screens.editor.EditorViewModel
import com.scclovez.note.ui.screens.home.HomeScreen
import com.scclovez.note.ui.screens.home.HomeViewModel
import com.scclovez.note.ui.screens.settings.SettingsScreen
import com.scclovez.note.ui.screens.settings.SettingsViewModel
import com.scclovez.note.ui.screens.tags.TagsScreen
import com.scclovez.note.ui.screens.tags.TagsViewModel
import com.scclovez.note.ui.screens.trash.TrashViewModel
import com.scclovez.note.ui.screens.vault.VaultScreen

data class IncomingLaunchRequest(
    val id: Long,
    val noteId: Long? = null,
    val sharedTitle: String? = null,
    val sharedText: String? = null,
    val sharedImageUris: List<Uri> = emptyList()
)

@Composable
fun SparkNoteNavHost(
    container: AppContainer,
    incomingRequest: IncomingLaunchRequest?,
    onConsumeIncomingRequest: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var homeInitialTagFilter by remember { mutableStateOf<Long?>(null) }
    var activeSharePayload by remember { mutableStateOf<IncomingLaunchRequest?>(null) }
    var isHomeSelectionMode by remember { mutableStateOf(false) }

    LaunchedEffect(incomingRequest) {
        if (incomingRequest != null) {
            if (incomingRequest.noteId != null && incomingRequest.noteId > 0L) {
                activeSharePayload = null
                navController.navigate(Routes.editorRoute(noteId = incomingRequest.noteId)) {
                    launchSingleTop = true
                }
            } else {
                activeSharePayload = incomingRequest
                navController.navigate(Routes.editorRoute(noteId = null, startWithChecklist = false)) {
                    launchSingleTop = true
                }
            }
            onConsumeIncomingRequest()
        }
    }

    val isTopLevelRoute = currentRoute in setOf(
        Routes.HOME,
        Routes.TAGS,
        Routes.VAULT,
        Routes.SETTINGS
    )

    val navigateTopLevel: (String) -> Unit = { route ->
        isHomeSelectionMode = false
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            enterTransition = { fadeIn(animationSpec = tween(200)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) }
        ) {
            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
                HomeScreen(
                    viewModel = vm,
                    initialTagFilter = homeInitialTagFilter,
                    onSelectionModeChange = { isHomeSelectionMode = it },
                    onOpenNote = { noteId ->
                        activeSharePayload = null
                        navController.navigate(Routes.editorRoute(noteId = noteId))
                    }
                )
                LaunchedEffect(homeInitialTagFilter) {
                    if (homeInitialTagFilter != null) {
                        homeInitialTagFilter = null
                    }
                }
            }

            composable(Routes.TAGS) {
                val vm: TagsViewModel = viewModel(factory = TagsViewModel.factory(container))
                TagsScreen(
                    viewModel = vm,
                    onSelectTagToFilter = { tagId ->
                        homeInitialTagFilter = tagId
                        navigateTopLevel(Routes.HOME)
                    }
                )
            }

            composable(Routes.VAULT) {
                val archiveVm: ArchiveViewModel = viewModel(factory = ArchiveViewModel.factory(container))
                val trashVm: TrashViewModel = viewModel(factory = TrashViewModel.factory(container))
                VaultScreen(
                    archiveViewModel = archiveVm,
                    trashViewModel = trashVm,
                    onOpenNote = { noteId ->
                        activeSharePayload = null
                        navController.navigate(Routes.editorRoute(noteId = noteId))
                    }
                )
            }

            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
                SettingsScreen(viewModel = vm)
            }

            composable(
                route = "${Routes.EDITOR}?noteId={noteId}&startWithChecklist={startWithChecklist}",
                arguments = listOf(
                    navArgument("noteId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("startWithChecklist") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                ),
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { it / 3 },
                        animationSpec = tween(240)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 3 },
                        animationSpec = tween(220)
                    ) + fadeOut(animationSpec = tween(180))
                }
            ) { entry ->
                val vm: EditorViewModel = viewModel(factory = EditorViewModel.factory(container))
                val argNoteId = entry.arguments?.getLong("noteId")?.takeIf { it > 0L }
                val startChecklist = entry.arguments?.getBoolean("startWithChecklist") ?: false
                val payload = if (argNoteId == null) activeSharePayload else null

                EditorScreen(
                    viewModel = vm,
                    noteId = argNoteId,
                    startWithChecklist = startChecklist,
                    sharedTitle = payload?.sharedTitle,
                    sharedText = payload?.sharedText,
                    sharedImageUris = payload?.sharedImageUris ?: emptyList(),
                    onBack = {
                        activeSharePayload = null
                        navController.popBackStack()
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = isTopLevelRoute && !(currentRoute == Routes.HOME && isHomeSelectionMode),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingGlassDock(
                currentRoute = currentRoute,
                onNavigate = navigateTopLevel,
                onCreateNote = { startWithChecklist ->
                    activeSharePayload = null
                    navController.navigate(Routes.editorRoute(startWithChecklist = startWithChecklist))
                }
            )
        }
    }
}
