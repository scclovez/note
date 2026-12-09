package com.scclovez.note.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.scclovez.note.AppContainer
import com.scclovez.note.R
import com.scclovez.note.ui.screens.archive.ArchiveScreen
import com.scclovez.note.ui.screens.archive.ArchiveViewModel
import com.scclovez.note.ui.screens.editor.EditorScreen
import com.scclovez.note.ui.screens.editor.EditorViewModel
import com.scclovez.note.ui.screens.home.HomeScreen
import com.scclovez.note.ui.screens.home.HomeViewModel
import com.scclovez.note.ui.screens.settings.SettingsScreen
import com.scclovez.note.ui.screens.settings.SettingsViewModel
import com.scclovez.note.ui.screens.tags.TagsScreen
import com.scclovez.note.ui.screens.tags.TagsViewModel
import com.scclovez.note.ui.screens.trash.TrashScreen
import com.scclovez.note.ui.screens.trash.TrashViewModel
import kotlinx.coroutines.launch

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
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var homeInitialTagFilter by remember { mutableStateOf<Long?>(null) }
    var activeSharePayload by remember { mutableStateOf<IncomingLaunchRequest?>(null) }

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
        Routes.ARCHIVE,
        Routes.TRASH,
        Routes.TAGS,
        Routes.SETTINGS
    )

    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        scope.launch { drawerState.close() }
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isTopLevelRoute,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                NavigationDrawerItem(
                    icon = { Icon(Icons.Filled.Lightbulb, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_notes)) },
                    selected = currentRoute == Routes.HOME,
                    onClick = { navigateTopLevel(Routes.HOME) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Filled.Tag, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_tags)) },
                    selected = currentRoute == Routes.TAGS,
                    onClick = { navigateTopLevel(Routes.TAGS) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_archive)) },
                    selected = currentRoute == Routes.ARCHIVE,
                    onClick = { navigateTopLevel(Routes.ARCHIVE) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_trash)) },
                    selected = currentRoute == Routes.TRASH,
                    onClick = { navigateTopLevel(Routes.TRASH) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                NavigationDrawerItem(
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_settings)) },
                    selected = currentRoute == Routes.SETTINGS,
                    onClick = { navigateTopLevel(Routes.SETTINGS) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME
        ) {
            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
                HomeScreen(
                    viewModel = vm,
                    initialTagFilter = homeInitialTagFilter,
                    onOpenDrawer = openDrawer,
                    onCreateNote = { startWithChecklist ->
                        activeSharePayload = null
                        navController.navigate(Routes.editorRoute(startWithChecklist = startWithChecklist))
                    },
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

            composable(Routes.ARCHIVE) {
                val vm: ArchiveViewModel = viewModel(factory = ArchiveViewModel.factory(container))
                ArchiveScreen(
                    viewModel = vm,
                    onOpenDrawer = openDrawer,
                    onOpenNote = { noteId ->
                        activeSharePayload = null
                        navController.navigate(Routes.editorRoute(noteId = noteId))
                    }
                )
            }

            composable(Routes.TRASH) {
                val vm: TrashViewModel = viewModel(factory = TrashViewModel.factory(container))
                TrashScreen(
                    viewModel = vm,
                    onOpenDrawer = openDrawer
                )
            }

            composable(Routes.TAGS) {
                val vm: TagsViewModel = viewModel(factory = TagsViewModel.factory(container))
                TagsScreen(
                    viewModel = vm,
                    onOpenDrawer = openDrawer,
                    onSelectTagToFilter = { tagId ->
                        homeInitialTagFilter = tagId
                        navigateTopLevel(Routes.HOME)
                    }
                )
            }

            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
                SettingsScreen(
                    viewModel = vm,
                    onOpenDrawer = openDrawer
                )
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
                )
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
    }
}
