package com.devvault.app.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.*
import com.devvault.app.DevVaultApp
import com.devvault.app.SharedLink
import com.devvault.presentation.entries.list.*
import com.devvault.presentation.entries.editor.*
import com.devvault.presentation.entries.detail.*
import com.devvault.presentation.tags.*
import kotlinx.coroutines.launch
import com.devvault.domain.model.ThemeMode
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween

@Composable
fun DevVaultNavigation(pendingShare: SharedLink? = null, themeMode: ThemeMode = ThemeMode.SYSTEM, onTheme: (ThemeMode) -> Unit = {}, onShareConsumed: (String) -> Unit = {}) {
    val container = (LocalContext.current.applicationContext as DevVaultApp).container
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val storageError by container.storageError.collectAsState()
    val currentEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(pendingShare?.id, currentEntry) {
        val creatingEntry = currentEntry?.destination?.route == "editor?entryId={entryId}" &&
            currentEntry?.arguments?.getLong("entryId", 0L) == 0L
        if (pendingShare != null && currentEntry != null && !creatingEntry && currentEntry?.destination?.route != "shared-editor") {
            // Reuse the shared editor, including its draft, even when it is below another screen.
            if (!navController.popBackStack("shared-editor", inclusive = false)) {
                navController.navigate("shared-editor") { launchSingleTop = true }
            }
        }
    }
    NavHost(navController = navController, startDestination = "entries",
        enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) },
        popEnterTransition = { fadeIn(tween(180)) }, popExitTransition = { fadeOut(tween(120)) }) {
        composable("entries") {
            val vm: EntryListViewModel = viewModel(factory = viewModelFactory { initializer {
                EntryListViewModel(createSavedStateHandle(), container.entryRepository, container.settingsRepository, container.tagRepository)
            } })
            EntryListScreen(vm, storageError, { scope.launch { container.recoverStorage() } },
                onAdd = { navController.navigate("editor?entryId=0") },
                onDetail = { navController.navigate("detail/$it") },
                onTags = { navController.navigate("tags") }, themeMode = themeMode, onTheme = onTheme)
        }
        composable("editor?entryId={entryId}", arguments = listOf(navArgument("entryId") { type = NavType.LongType; defaultValue = 0L })) { backStackEntry ->
            val vm: EntryEditorViewModel = viewModel(factory = viewModelFactory { initializer {
                EntryEditorViewModel(createSavedStateHandle(), container.entryRepository, container.tagRepository, container.fileStorage)
            } })
            ApplySharedLink(vm, pendingShare.takeIf { currentEntry?.id == backStackEntry.id }, onShareConsumed)
            EntryEditorScreen(vm, onFinished = { navController.popBackStack() }, onSaved = { id ->
                navController.popBackStack()
                if (navController.currentDestination?.route != "detail/{entryId}") navController.navigate("detail/$id")
            })
        }
        composable("shared-editor") { backStackEntry ->
            val vm: EntryEditorViewModel = viewModel(factory = viewModelFactory { initializer {
                EntryEditorViewModel(createSavedStateHandle(), container.entryRepository, container.tagRepository, container.fileStorage)
            } })
            ApplySharedLink(vm, pendingShare.takeIf { currentEntry?.id == backStackEntry.id }, onShareConsumed)
            EntryEditorScreen(vm, onFinished = { navController.popBackStack() }, onSaved = { id ->
                navController.popBackStack()
                navController.navigate("detail/$id")
            })
        }
        composable("detail/{entryId}", arguments = listOf(navArgument("entryId") { type = NavType.LongType })) {
            val vm: EntryDetailViewModel = viewModel(factory = viewModelFactory { initializer {
                EntryDetailViewModel(createSavedStateHandle(), container.entryRepository, container.fileStorage)
            } })
            EntryDetailScreen(vm, onBack = { navController.popBackStack() },
                onEdit = { navController.navigate("editor?entryId=$it") })
        }
        composable("tags") {
            val vm: TagListViewModel = viewModel(factory = viewModelFactory { initializer {
                TagListViewModel(createSavedStateHandle(), container.tagRepository)
            } })
            TagListScreen(vm, onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun ApplySharedLink(vm: EntryEditorViewModel, pendingShare: SharedLink?, onShareConsumed: (String) -> Unit) {
    val state by vm.state.collectAsState()
    // A share received during file import/save waits for that operation to finish.
    LaunchedEffect(pendingShare?.id, state.busy, state.finished) {
        pendingShare?.let { share ->
            if (vm.acceptSharedContent(share.id, share.text, share.url, share.uris, share.error)) onShareConsumed(share.id)
        }
    }
}
