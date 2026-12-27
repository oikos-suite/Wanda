package com.wander.android.ui.screens.player.face

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.FRAME_MS
import com.wander.android.ui.components.GestureShotTracks
import com.wander.android.ui.components.PulledPageBack
import com.wander.android.ui.components.player.CoverNeighbours
import com.wander.android.ui.components.player.CoverTravel
import com.wander.android.ui.components.player.MorphingArtwork
import com.wander.android.ui.components.player.PlayerArtworkAnchors
import com.wander.android.ui.components.player.rememberTrackSwipeState
import com.wander.android.ui.components.rememberPagePull
import com.wander.android.ui.screens.player.PlayerHeart
import com.wander.android.ui.screens.player.PlayerSeekBar
import com.wander.android.ui.screens.player.PlayerStatus
import com.wander.android.ui.screens.player.PlayerTitleBlock
import com.wander.android.ui.screens.player.PlayerTopBar
import com.wander.android.ui.screens.player.TitledSong
import com.wander.android.ui.screens.player.TrackInset
import com.wander.android.ui.screens.player.TransportCalls
import com.wander.android.ui.screens.player.lens.LensCalls
import com.wander.android.ui.screens.player.lens.LensReadout
import com.wander.android.ui.screens.player.lens.LensedSeekBar
import com.wander.android.ui.screens.player.lens.rememberSeekLens
import com.wander.android.ui.screens.player.lyrics.LyricsClock
import com.wander.android.ui.screens.player.lyrics.LyricsPage
import com.wander.android.ui.screens.player.lyrics.TuneButton
import com.wander.android.ui.screens.player.lyrics.rememberLyricsReading
import com.wander.android.ui.screens.queue.QueueHead
import com.wander.android.ui.screens.queue.QueueTab
import com.wander.android.ui.screens.queue.QueueUpNext
import com.wander.android.ui.screens.queue.rememberQueueEntries
import com.wander.android.ui.theme.CoverGroundTheme
import com.wander.android.ui.theme.CoverTintedTheme
import com.wander.android.ui.theme.WanderTheme
import com.wander.android.ui.theme.rememberCoverSeedColor

/**
 * The whole player on the film's clock, with every piece of the real one: only the player behind it,
 * which would need a service, is a clock and a list.
 */
@Composable
internal fun FacesShotPage(song: ShotSong, dark: Boolean, onBarPlaced: (Rect) -> Unit = {}) {
    WanderTheme(dynamicColor = false, darkTheme = dark) {
        val track = GestureShotTracks[song.cover].copy(title = "Rouge vif", artist = "Léo")
        val seed = rememberCoverSeedColor(track.artworkUrl)
        CoverTintedTheme(seedColor = seed, base = MaterialTheme.colorScheme, dark = dark, amoled = false) {
            // As the sheet the player lives in: its ground, and the ink that goes with it.
            CoverGroundTheme {
                Surface(color = MaterialTheme.colorScheme.background) { ShotPlayer(song, track, onBarPlaced) }
            }
        }
    }
}

@Composable
private fun ShotPlayer(song: ShotSong, track: UnifiedTrack, onBarPlaced: (Rect) -> Unit) {
    val faces = rememberPlayerFaces()
    PulledPageBack(faces)
    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(song.startMs) }
    var offsetMs by remember { mutableLongStateOf(0L) }
    var shape by remember { mutableStateOf(ShotShape.takeIf { song.isMeasured }) }
    var isAsked by remember { mutableStateOf(false) }
    LaunchedEffect(isAsked) {
        if (!isAsked) return@LaunchedEffect
        repeat(MEASURING_FRAMES) { withFrameMillis {} }
        shape = ShotShape
    }
    LaunchedEffect(isPlaying) { while (isPlaying) withFrameMillis { positionMs += FRAME_MS } }
    val state = PlaybackState(
        currentTrack = track,
        queue = listOf(track) + GestureShotTracks.filterIndexed { i, _ -> i != song.cover },
        currentIndex = 0,
        isPlaying = isPlaying,
        durationMs = song.lens.durationMs
    )
    val clock = LyricsClock({ positionMs }, offsetMs, { positionMs = it }, { offsetMs += it })
    val lens = rememberSeekLens()
    val anchors = remember { PlayerArtworkAnchors() }
    val reading = rememberLyricsReading(song.lyrics)
    var isLiked by remember { mutableStateOf(false) }
    val like: (UnifiedTrack) -> Unit = { isLiked = !isLiked }
    val titled = TitledSong(track, 0, onOpenArtist = {}, onOpenAlbum = {})

    Box(Modifier.fillMaxSize().onGloballyPositioned(anchors::onRootPositioned)) {
        Box(Modifier.size(44.dp).onGloballyPositioned(anchors::onMiniPositioned))
        MorphingArtwork(
            url = track.artworkUrl,
            contentDescription = null,
            anchors = anchors,
            travel = remember(faces) { CoverTravel({ 1f }, { 1f }, { faces.open }) },
            swipe = rememberTrackSwipeState(),
            neighbours = CoverNeighbours(null, null, waitInSight = false)
        )
        FacesLayout(
            faces = faces,
            lens = lens,
            immersive = false,
            shown = { 1f },
            slots = FaceSlots(
                cover = { Box(Modifier.fillMaxSize().onGloballyPositioned(anchors::onFullPositioned)) },
                topBar = {
                    val status = PlayerStatus(null, null, {}, SleepTimerState.Off, {})
                    PlayerTopBar(status, onMinimize = {}, onOpenMenu = {})
                },
                title = { PlayerTitleBlock(titled) { PlayerHeart(track, isLiked, like, 28.dp) } },
                sungLine = {
                    SungLine(song.lyrics, { clock }, wordByWord = true) { faces.show(PlayerFace.LYRICS) }
                },
                header = {
                    FaceHeader(faces, track, 0) {
                        if (faces.isLyricsShown) TuneButton(reading)
                        PlayerHeart(track, isLiked, like, 24.dp)
                    }
                },
                queue = { ShotQueue(state, faces) },
                lyrics = {
                    LyricsPage(faces, song.lyrics, reading, clock, wordByWord = true)
                },
                readout = { LensReadout(lens, song.lens) },
                controls = {
                    val calls = TransportCalls({ isPlaying = !isPlaying }, {}, {}, {}, { false }, {}, {})
                    FaceControls(faces, lens, state, calls, onOpenQueue = { faces.toggle(PlayerFace.QUEUE) }) {
                        LensedSeekBar(
                            lens = lens,
                            song = song.lens,
                            shape = shape,
                            place = WavePlace,
                            isSeekable = true,
                            calls = LensCalls(
                                playing = { positionMs.toFloat() / song.lens.durationMs },
                                onGrab = { isAsked = true },
                                onSeek = { positionMs = (it * song.lens.durationMs).toLong() }
                            ),
                            modifier = Modifier
                                .outToEdges(TrackInset)
                                .onGloballyPositioned { onBarPlaced(it.boundsInRoot()) }
                        ) {
                            PlayerSeekBar(positionMs, song.lens.durationMs, onSeek = {}, isPlaying = isPlaying)
                        }
                    }
                }
            )
        )
    }
}

@Composable
private fun ShotQueue(
    state: PlaybackState,
    faces: PlayerFaces
) = Column(Modifier.nestedScroll(rememberPagePull(faces))) {
    QueueHead(
        tab = QueueTab.UP_NEXT,
        meta = {
            Text(
                "Encore 38 min · jusqu’à 21:48",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        menu = { IconButton({}) { Icon(Icons.Rounded.MoreVert, null) } }
    )
    Box(Modifier.dissolvingEdges(top = 12.dp) { 32.dp }) {
        QueueUpNext(rememberQueueEntries(state), true, {}, { _, _ -> }, {}, {}, footer = null)
    }
}

private const val MEASURING_FRAMES = 45
