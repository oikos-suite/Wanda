package com.wander.android.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.wander.android.core.permissions.hasPermission
import com.wander.android.ui.bar.BarMotion
import com.wander.android.ui.bar.ShellBar
import com.wander.android.ui.components.listen.ListenSheet
import com.wander.android.ui.components.player.PlayerSheetState
import com.wander.android.ui.navigation.DockShortcut
import com.wander.android.ui.navigation.LocalTabReselection
import com.wander.android.ui.navigation.NavLayoutViewModel
import com.wander.android.ui.navigation.ShellRequest
import com.wander.android.ui.navigation.TopLevelDestination
import com.wander.android.ui.navigation.WanderDockRow

/**
 * The dock: search beside the buttons the user keeps in it. Beside a rail ([railInset] wide), which
 * has those buttons already, it is the search field alone.
 */
@Composable
internal fun BoxScope.WanderAppBar(
    navController: NavHostController,
    viewModel: WanderAppViewModel,
    currentRoute: String?,
    railInset: Dp,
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
    val hasRail = railInset > 0.dp

    ShellBar(
        motion = motion,
        sheetState = sheetState,
        modifier = Modifier
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(if (hasRail) WindowInsetsSides.End else WindowInsetsSides.Horizontal)
            )
            .padding(start = railInset)
            .widthIn(max = if (hasRail) BesideRailMaxWidth else Dp.Unspecified)
    ) {
        WanderDockRow(
            currentRoute = currentRoute?.substringBefore("?"),
            query = query,
            items = if (hasRail) emptyList() else items,
            onOpenItem = { navController.openDockItem(it, reselection) },
            onOpenLibrary = { navController.switchTab(TopLevelDestination.LIBRARY) },
            // Typing searches over whichever tab is showing (`SearchLayer`), so that ending the
            // search leaves you where you started.
            onQueryChange = viewModel::setSearchQuery,
            onListen = onListen,
            onSearchFocusChanged = viewModel::setSearchFocused,
            focusSearch = shellRequest == ShellRequest.FOCUS_SEARCH,
            onSearchFocusRequested = { viewModel.consumeShellRequest(ShellRequest.FOCUS_SEARCH) },
            shortcutsOf = { DockShortcut.of(it, libraryTabs) },
            onOpenShortcut = { navController.openDockShortcut(it, reselection, navLayout::jumpInLibrary) }
        )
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

/** Past this the search field beside a rail is wider than anything typed into it. */
private val BesideRailMaxWidth = 640.dp
