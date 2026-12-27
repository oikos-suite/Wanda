package com.wander.android.ui.screens.player

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.orderedIndices
import com.wander.android.core.playback.playPosition
import com.wander.android.data.model.LyricsSyncType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.syncType
import com.wander.android.ui.screens.player.face.FaceControls
import com.wander.android.ui.screens.player.face.FaceHeader
import com.wander.android.ui.screens.player.face.FaceSlots
import com.wander.android.ui.screens.player.face.FacesLayout
import com.wander.android.ui.screens.player.face.PlayerFace
import com.wander.android.ui.screens.player.face.PlayerFaces
import com.wander.android.ui.screens.player.face.PlayerSeek
import com.wander.android.ui.screens.player.face.SeekSong
import com.wander.android.ui.screens.player.face.SungLine
import com.wander.android.ui.screens.player.face.lyricsAlpha
import com.wander.android.ui.screens.player.face.sungWords
import com.wander.android.ui.screens.player.lens.LensReadout
import com.wander.android.ui.screens.player.lens.LensSong
import com.wander.android.ui.screens.player.lens.rememberSeekLens
import com.wander.android.ui.screens.player.lyrics.LitStatusBar
import com.wander.android.ui.screens.player.lyrics.LitTheme
import com.wander.android.ui.screens.player.lyrics.LyricsFace
import com.wander.android.ui.screens.player.lyrics.TuneButton
import com.wander.android.ui.screens.player.lyrics.rememberLyricsReading
import com.wander.android.ui.screens.player.relief.rememberTrackSound
import com.wander.android.ui.screens.queue.QueueFace

/** The whole cover's place on the player, which the sheet fills: it draws the one cover there is. */
internal class CoverPlace(
    /** Reserves and reports the space. */
    val slot: @Composable () -> Unit,
    /** The sheet's drag-to-skip, kept on the artwork it moves. */
    val skipSwipe: Modifier,
    /** The cover fills the screen behind everything else instead of ending above the controls. */
    val fillsScreen: Boolean,
    /** A queue index whose name to show ahead of the player; see `PlayerCoverCarousel`. */
    val previewIndex: Int?
)

/** Where the player leads. */
internal class PlayerWays(
    val onOpenQueue: () -> Unit,
    /** Collapses the player sheet back to the docked strip. */
    val onMinimize: () -> Unit,
    val onOpenArtist: (String, String?) -> Unit,
    val onOpenAlbum: (String) -> Unit,
    val onOpenJam: () -> Unit
)

/**
 * The full player over its cover: what each of its [faces] shows, over one set of controls.
 *
 * @param shown how much of it there is while it opens over the docked strip; read as it draws.
 * @param ground the room the lyrics are lit in; see `CoverLights`.
 */
@Composable
internal fun NowPlayingScreen(
    playerConnection: PlayerConnection,
    faces: PlayerFaces,
    cover: CoverPlace,
    ways: PlayerWays,
    ground: Color,
    shown: () -> Float,
    modifier: Modifier = Modifier,
    viewModel: NowPlayingViewModel = hiltViewModel()
) {
    val state by playerConnection.state.collectAsStateWithLifecycle()
    // Composed only while the full player is out: lets the toggle look for the other form.
    DisposableEffect(viewModel) { viewModel.setPlayerOpen(true); onDispose { viewModel.setPlayerOpen(false) } }
    val track = state.currentTrack ?: return

    val isDebugMode by viewModel.isDebugMode.collectAsStateWithLifecycle()
    if (isDebugMode) {
        val streamDebug by viewModel.streamDebug.collectAsStateWithLifecycle()
        PlaybackDebugOverlay(track, streamDebug, state.durationMs)
    }
    val dialogs = rememberPlayerDialogs()
    PlayerDialogHost(
        dialogs, state, track, playerConnection, viewModel, ways.onOpenQueue, ways.onOpenArtist, ways.onOpenAlbum
    )

    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val likedTrackIds by viewModel.likedTrackIds.collectAsStateWithLifecycle()
    val isLiked = track.id in likedTrackIds
    val song = titledSong(state, track, cover.previewIndex, ways)
    val lineAt = rememberScrubLyricLookup(viewModel, track.id)
    val lens = rememberSeekLens()
    val sound = rememberTrackSound(viewModel, track, state.durationMs)
    val lensSong = remember(sound, lineAt, state.durationMs) { LensSong(state.durationMs, sound.refrains, lineAt) }
    val reading = rememberLyricsReading(lyrics)
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)

    LitStatusBar(faces.isLit, shown)
    LitTheme(faces.isLit, ground) {
        FacesLayout(
            faces = faces,
            lens = lens,
            immersive = cover.fillsScreen,
            shown = shown,
            modifier = modifier,
            slots = FaceSlots(
                cover = {
                    PlayerCover(
                        track = track,
                        isAway = faces.isUp,
                        isLiked = isLiked,
                        onLike = viewModel::like,
                        onOpenLyrics = { faces.show(PlayerFace.LYRICS) },
                        onOpenSpeedPitch = { dialogs.up = PlayerDialog.SPEED },
                        skipSwipe = cover.skipSwipe,
                        slot = cover.slot
                    )
                },
                topBar = {
                    PlayerTopBar(
                        status = playerStatus(viewModel, ways.onOpenJam),
                        album = song.shown.album,
                        onOpenAlbum = song.shown.albumId?.let { id -> { ways.onOpenAlbum(id) } },
                        onMinimize = ways.onMinimize,
                        onOpenMenu = { dialogs.isMenuUp = true }
                    )
                },
                title = { PlayerTitleBlock(song) { PlayerHeart(track, isLiked, viewModel::toggleLike, 28.dp) } },
                sungLine = {
                    SungLine(sungWords(lyrics, lineAt, playerConnection)) { faces.show(PlayerFace.LYRICS) }
                },
                header = {
                    FaceHeader(faces, song.shown, song.position, Modifier.windowInsetsPadding(sides)) {
                        if (faces.isLyricsShown && lyrics.syncType() != LyricsSyncType.NONE) {
                            TuneButton(reading, Modifier.graphicsLayer { alpha = faces.lyricsAlpha })
                        }
                        PlayerHeart(track, isLiked, viewModel::toggleLike, 24.dp)
                    }
                },
                queue = { QueueFace(faces, state, playerConnection, ways.onOpenArtist, ways.onOpenAlbum) },
                lyrics = {
                    val wordByWord by viewModel.isLetterByLetterLyricsEnabled.collectAsStateWithLifecycle()
                    LyricsFace(faces, playerConnection, track, lyrics, reading, wordByWord)
                },
                readout = { LensReadout(lens, lensSong) },
                controls = {
                    val calls = remember(playerConnection) { TransportCalls(playerConnection) }
                    FaceControls(faces, lens, state, calls, ways.onOpenQueue) {
                        PlayerSeek(playerConnection, state, track, SeekSong(lens, sound, lensSong))
                    }
                }
            )
        )
    }
}

/** The name the player shows: a radio's current song, or the one a swipe is about to land on. */
private fun titledSong(state: PlaybackState, track: UnifiedTrack, previewIndex: Int?, ways: PlayerWays): TitledSong {
    val preview = previewIndex?.let(state.queue::getOrNull)
    val shown = preview ?: state.shownTrack ?: track
    val namesArtist = preview?.let { !it.isLive } ?: (!track.isLive || state.liveNowPlaying?.artist != null)
    return TitledSong(
        shown = shown,
        position = if (preview != null) state.orderedIndices.indexOf(previewIndex) else state.playPosition,
        onOpenArtist = { ways.onOpenArtist(shown.artist, shown.artistId) }.takeIf { namesArtist }
    )
}

@Composable
private fun playerStatus(viewModel: NowPlayingViewModel, onOpenJam: () -> Unit): PlayerStatus {
    val jam by viewModel.jam.collectAsStateWithLifecycle()
    val mediaToggle by viewModel.mediaToggle.collectAsStateWithLifecycle()
    val sleepTimer by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    return PlayerStatus(jam, mediaToggle, viewModel::swapMediaType, sleepTimer, onOpenJam)
}
