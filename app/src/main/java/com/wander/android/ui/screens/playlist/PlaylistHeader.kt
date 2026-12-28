package com.wander.android.ui.screens.playlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.nameRes
import com.wander.android.ui.components.CollapsingTitleState
import com.wander.android.ui.components.HeroMeta
import com.wander.android.ui.components.collapsingTitleSource
import com.wander.android.ui.components.rememberDownloadAll
import com.wander.android.ui.screens.album.AlbumHero
import com.wander.android.ui.screens.album.CollectionActions

/** The playlist's cover, title and buttons, over "Subsonic, 24 tracks, its description". */
@Composable
internal fun PlaylistHeader(
    playlist: UnifiedPlaylist?,
    tracks: List<UnifiedTrack>,
    shareActions: PlaylistShareActions,
    artworkUrl: String?,
    titleState: CollapsingTitleState,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onMore: () -> Unit,
    sharedKey: String? = null
) {
    AlbumHero(
        title = playlist?.name ?: stringResource(R.string.playlist_fallback_title),
        artworkUrl = artworkUrl,
        actions = CollectionActions(
            onPlay = onPlay,
            onShuffle = onShuffle,
            onDownload = rememberDownloadAll(tracks),
            downloadLabel = R.string.playlist_download_all,
            onMore = onMore
        ),
        titleModifier = Modifier.collapsingTitleSource(titleState),
        sharedKey = sharedKey
    ) {
        HeroMeta(
            listOfNotNull(
                playlistFacts(playlist, tracks),
                shareActions.sharedWith?.let {
                    stringResource(R.string.playlist_shared_badge, stringResource(visibilityTitle(it)))
                },
                playlist?.comment?.takeIf { it.isNotBlank() }
            ).joinToString()
        )
    }
}

/** "Subsonic, 24 tracks". */
@Composable
internal fun playlistFacts(playlist: UnifiedPlaylist?, tracks: List<UnifiedTrack>): String {
    val count = playlist?.songCount?.takeIf { it > 0 } ?: tracks.size
    return listOfNotNull(
        playlist?.source?.let { stringResource(it.nameRes) },
        pluralStringResource(R.plurals.collection_track_count, count, count)
    ).joinToString()
}
