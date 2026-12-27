package com.wander.android.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.wander.android.core.permissions.hasPermission
import com.wander.android.ui.bar.BarMotion
import com.wander.android.ui.bar.BarSearch
import com.wander.android.ui.bar.BarSearchCalls
import com.wander.android.ui.bar.BarTab
import com.wander.android.ui.bar.BarTabCalls
import com.wander.android.ui.bar.BarTabs
import com.wander.android.ui.bar.ShellBar
import com.wander.android.ui.components.listen.ListenSheet
import com.wander.android.ui.components.player.PlayerSheetState
import com.wander.android.ui.navigation.DockShortcut
import com.wander.android.ui.navigation.LocalTabReselection
import com.wander.android.ui.navigation.NavLayoutViewModel
import com.wander.android.ui.navigation.Routes
import com.wander.android.ui.navigation.ShellRequest
import com.wander.android.ui.navigation.TopLevelDestination

/**
 * The bar with the app's own tabs and search in it. Beside a rail, which has the tabs already
 * ([hasRail]), it is the search field alone.
 */
@Composable
internal fun BoxScope.WanderAppBar(
    navController: NavHostController,
    viewModel: WanderAppViewModel,
    currentRoute: String?,
    hasRail: Boolean,
    motion: BarMotion,
    sheetState: PlayerSheetState
) {
    val shellRequest by viewModel.shellRequest.collectAsStateWithLifecycle()
    val onListen = rememberListening(
        isAsked = shellRequest == ShellRequest.LISTEN,
        onAnswered = { viewModel.consumeShellRequest(ShellRequest.LISTEN) }
    )
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val reselection = LocalTabReselection.current
    val navLayout = hiltViewModel<NavLayoutViewModel>()
    val items by navLayout.dockItems.collectAsStateWithLifecycle()
    val libraryTabs by navLayout.libraryTabs.collectAsStateWithLifecycle()
    val tabs = remember(items, hasRail) { if (hasRail) emptyList() else (listOf(null) + items).map(::BarTab) }

    var isFocused by remember { mutableStateOf(false) }
    val route = currentRoute?.substringBefore("?")
    val focusManager = LocalFocusManager.current
    LaunchedEffect(route) {
        if (route != TopLevelDestination.LIBRARY.route) focusManager.clearFocus()
    }

    ShellBar(motion, sheetState) {
        BarTabs(
            tabs = tabs,
            shownRoute = if (tabs.any { it.route == route }) route else reselection.owner,
            // Results stay under their words, so the field stays out with the keyboard put away.
            isSearching = isFocused || (query.isNotBlank() && currentRoute in Routes.topLevel),
            calls = BarTabCalls(
                onOpen = { tab ->
                    when (val item = tab.item) {
                        null -> navController.selectTab(TopLevelDestination.HOME, reselection)
                        else -> navController.openDockItem(item, reselection)
                    }
                },
                shortcutsOf = { tab -> tab.item?.let { DockShortcut.of(it, libraryTabs) }.orEmpty() },
                onOpenShortcut = { navController.openDockShortcut(it, reselection, navLayout::jumpInLibrary) }
            )
        ) { open ->
            BarSearch(
                query = query,
                open = open,
                wantsFocus = shellRequest == ShellRequest.FOCUS_SEARCH,
                calls = BarSearchCalls(
                    onQueryChange = viewModel::setSearchQuery,
                    onListen = onListen,
                    onClose = focusManager::clearFocus,
                    onFocusChanged = { hasFocus ->
                        isFocused = hasFocus
                        viewModel.setSearchFocused(hasFocus)
                        if (hasFocus) navController.switchTab(TopLevelDestination.LIBRARY)
                    },
                    onFocusTaken = { viewModel.consumeShellRequest(ShellRequest.FOCUS_SEARCH) }
                )
            )
        }
    }
}

/**
 * Opens the sheet that names a song playing nearby, through the microphone's permission. A launcher
 * shortcut asks for the same thing from outside ([isAsked]).
 */
@Composable
private fun rememberListening(isAsked: Boolean, onAnswered: () -> Unit): () -> Unit {
    val context = LocalContext.current
    var isOpen by remember { mutableStateOf(false) }
    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isOpen = it }
    val listen = {
        if (context.hasPermission(Manifest.permission.RECORD_AUDIO)) {
            isOpen = true
        } else {
            microphone.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    LaunchedEffect(isAsked) {
        if (isAsked) {
            onAnswered()
            listen()
        }
    }
    if (isOpen) ListenSheet(onDismiss = { isOpen = false }, onOpenTrack = { isOpen = false })
    return listen
}
