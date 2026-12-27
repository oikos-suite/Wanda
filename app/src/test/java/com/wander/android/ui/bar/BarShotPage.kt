package com.wander.android.ui.bar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.GestureShotTracks
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.MiniCalls
import com.wander.android.ui.components.MiniLook
import com.wander.android.ui.components.MiniPlayer
import com.wander.android.ui.components.player.CoverNeighbours
import com.wander.android.ui.components.player.CoverTravel
import com.wander.android.ui.components.player.DockedDismiss
import com.wander.android.ui.components.player.DockedLook
import com.wander.android.ui.components.player.MorphingArtwork
import com.wander.android.ui.components.player.PlayerArtworkAnchors
import com.wander.android.ui.components.player.PlayerSheet
import com.wander.android.ui.components.player.rememberDockedLook
import com.wander.android.ui.components.player.rememberPlayerSheetState
import com.wander.android.ui.components.player.rememberTrackSwipeState
import com.wander.android.ui.components.player.smoothStep
import com.wander.android.ui.components.rememberGlass
import com.wander.android.ui.components.shellGlassSource
import com.wander.android.ui.navigation.DockItem
import com.wander.android.ui.navigation.DockShortcut
import com.wander.android.ui.navigation.SHOT_ROWS
import com.wander.android.ui.navigation.ShotRow
import com.wander.android.ui.navigation.TopLevelDestination
import com.wander.android.ui.rememberDockScrollAway
import com.wander.android.ui.screens.library.LibraryTab
import com.wander.android.ui.theme.CoverTintedTheme
import com.wander.android.ui.theme.WanderTheme
import com.wander.android.ui.theme.rememberCoverSeedColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** What the page under the bar is doing, for a test to set and to look at. */
@Stable
internal class BarShot(hasMusic: Boolean = true, val glass: Boolean = true, val dark: Boolean = false) {
    var hasMusic by mutableStateOf(hasMusic)
    var hasTabs by mutableStateOf(true)
    var route by mutableStateOf<String?>(TopLevelDestination.HOME.route)
    var opened by mutableStateOf<DockShortcut?>(null)
    var isSearching by mutableStateOf(false)
    var query by mutableStateOf("")
}

/** A page of bright covers under the real bar and the real docked player, on the film's clock. */
@Composable
internal fun BarShotPage(shot: BarShot) {
    WanderTheme(dynamicColor = false, darkTheme = shot.dark) {
        val seed = rememberCoverSeedColor(ShotTrack.artworkUrl)
        CoverTintedTheme(seedColor = seed, base = MaterialTheme.colorScheme, dark = shot.dark, amoled = false) {
            CompositionLocalProvider(LocalGlass provides rememberGlass(shot.glass)) {
                val focused = remember { MutableStateFlow(false) }
                val away = rememberDockScrollAway(shot.route, focused)
                val bar = rememberBarMotion(BarNeeds(true, shot.hasTabs, shot.hasMusic, away.hidden))
                Box(Modifier.fillMaxSize()) {
                    CoverPage(shot, Modifier.fillMaxSize().shellGlassSource().nestedScroll(away.connection))
                    ShotBar(shot, bar) { away.show() }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ShotBar(shot: BarShot, bar: BarMotion, onShow: () -> Unit) {
    val sheet = rememberPlayerSheetState()
    var wantsFocus by remember { mutableStateOf(false) }
    ShellBar(bar, sheet) {
        BarTabs(
            tabs = remember { (listOf(null) + DockItem.Default).map(::BarTab) },
            route = shot.route,
            isSearching = shot.isSearching,
            calls = BarTabCalls(
                onOpen = { shot.route = it.route },
                shortcutsOf = { tab -> tab.item?.let { DockShortcut.of(it, LibraryTab.Default) }.orEmpty() },
                onOpenShortcut = { shot.opened = it }
            )
        ) {
            val calls = BarSearchCalls(
                onQueryChange = { shot.query = it },
                onListen = {},
                onFocusChanged = { shot.isSearching = it },
                onFocusTaken = { wantsFocus = false }
            )
            BarSearch(shot.query, wantsFocus, calls)
        }
    }
    val look = rememberDockedLook(bar, sheet)
    val dismiss = remember { DockedDismiss({ true }, { shot.hasMusic = false }) }
    PlayerSheet(sheet, bar, isVisible = shot.hasMusic, dockedDismiss = dismiss) { progress, raw, _ ->
        val scope = rememberCoroutineScope()
        ShotSheet(look, progress, raw, onOpen = { scope.launch { sheet.expand() } }) {
            onShow()
            wantsFocus = true
        }
    }
}

/** The docked line and the cover that travels off it; what the player holds once open is filmed on its own. */
@Composable
private fun ShotSheet(
    look: DockedLook,
    progress: () -> Float,
    raw: () -> Float,
    onOpen: () -> Unit,
    onSearch: () -> Unit
) {
    val anchors = remember { PlayerArtworkAnchors() }
    val swipe = rememberTrackSwipeState()
    var isPlaying by remember { mutableStateOf(true) }
    Box(Modifier.fillMaxSize().onGloballyPositioned(anchors::onRootPositioned)) {
        MiniPlayer(
            track = ShotTrack,
            isPlaying = isPlaying,
            isBuffering = false,
            progress = { PLAYED },
            calls = MiniCalls({ isPlaying = !isPlaying }, {}, onSearch),
            look = remember(look) {
                MiniLook(
                    fold = look.fold,
                    content = { look.shown() * (1f - smoothStep(progress(), 0f, 0.30f)) },
                    cover = { if (progress() > 0f) 0f else look.shown() },
                    swipe = { 0f }
                )
            },
            modifier = Modifier.padding(horizontal = BarSideGap).height(BarStripHeight).clickable(onClick = onOpen),
            coverModifier = Modifier.onGloballyPositioned(anchors::onMiniPositioned)
        )
        Box(Modifier.fillMaxWidth().height(520.dp).onGloballyPositioned(anchors::onFullPositioned))
        MorphingArtwork(
            url = ShotTrack.artworkUrl,
            contentDescription = null,
            anchors = anchors,
            travel = remember(look) { CoverTravel(progress, raw, { 0f }, look.fold) },
            swipe = swipe,
            neighbours = CoverNeighbours(null, null, waitInSight = false),
            alpha = { if (progress() == 0f) 0f else 1f }
        )
    }
}

@Composable
private fun CoverPage(shot: BarShot, modifier: Modifier) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val shortcut = shot.opened
                val title = if (shortcut == null) {
                    "Bonsoir"
                } else {
                    stringResource(shortcut.parent.label) + " · " + stringResource(shortcut.label)
                }
                Text(title, style = MaterialTheme.typography.displaySmall)
            }
            items(SHOT_ROWS) { (title, artist, colors) -> ShotRow(title, artist, colors) }
        }
    }
}

private val ShotTrack = GestureShotTracks[1].copy(title = "Rouge vif", artist = "Léo")
private const val PLAYED = 0.38f
