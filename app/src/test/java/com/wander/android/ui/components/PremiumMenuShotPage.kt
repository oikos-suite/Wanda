package com.wander.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.player.MiniBleedingCover
import com.wander.android.ui.components.player.MiniCoverBleedWidth
import com.wander.android.ui.components.player.MiniStripHeight
import com.wander.android.ui.components.player.MiniStripSubtitle
import com.wander.android.ui.theme.WanderTheme

/**
 * The gesture page's playlist rows with what the menu's premium details need around them: the
 * shell's finger watcher for press-slide-release ([followsMenuDrag]), the queued cover's flight
 * ([QueueFlight]) and, at the bottom, a mini player strip made of the real strip's cover and
 * second line ([MiniStripSubtitle]), since the real one needs a running player. [playlistMenu]
 * opens the playlist's own sheet instead of a track's.
 */
@Composable
internal fun PremiumMenuShotPage(
    held: MutableState<UnifiedTrack?>,
    playlistMenu: MutableState<Boolean>,
    rows: MutableMap<String, Rect>
) {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        val blur = remember { BackdropBlurController() }
        CompositionLocalProvider(LocalBackdropBlur provides blur) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().followsMenuDrag()) {
                    Box(Modifier.fillMaxSize().backdropBlur(enabled = true) { blur.amount() }) {
                        Column(Modifier.padding(top = 48.dp)) {
                            Text(
                                text = ShotPlaylist.name,
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                            GestureShotTracks.take(SHOWN_ROWS).forEach { track -> ShotRow(track, held, rows) }
                        }
                        ShotMiniStrip(GestureShotTracks.last(), Modifier.align(Alignment.BottomCenter))
                    }
                    QueueFlight()
                }
                held.value?.let { track -> ShotMenu(track, inPlaylist = true) { held.value = null } }
                if (playlistMenu.value) {
                    PlaylistActionsSheet(
                        playlist = ShotPlaylist,
                        onPlay = {},
                        onPlayNext = {},
                        onAddToQueue = {},
                        onDismiss = { playlistMenu.value = false },
                        onAddToPlaylist = {},
                        onShare = {},
                        onDelete = {}
                    )
                }
            }
        }
    }
}

/** The strip's cover and two lines, where the real strip has them, reporting where its cover is. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShotMiniStrip(track: UnifiedTrack, modifier: Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier.fillMaxWidth().height(MiniStripHeight + 32.dp)
    ) {
        Box(Modifier.padding(bottom = 32.dp)) {
            MiniBleedingCover(
                url = track.artworkUrl,
                alpha = { 1f },
                modifier = Modifier
                    .reportsScreenBounds {
                        QueueAnswer.miniCover = Rect(it.left, it.top, it.left + it.height, it.bottom)
                        QueueAnswer.miniShown = { true }
                    }
                    .width(MiniCoverBleedWidth)
                    .fillMaxHeight()
            )
            Column(Modifier.align(Alignment.CenterStart).padding(start = 64.dp, end = 16.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
                MiniStripSubtitle(track.artist)
            }
        }
    }
}

internal val ShotPlaylist = UnifiedPlaylist(
    id = "nav_pl_1",
    source = SourceType.NAVIDROME,
    name = "Late night drive",
    coverArtUrl = shotCover("5"),
    songCount = 9
)

/** Rows above the strip, so none sits under it. */
private const val SHOWN_ROWS = 8
