package com.wander.android.ui.screens.player.lens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.model.Refrain
import com.wander.android.data.model.TrackRelief
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.FRAME_MS
import com.wander.android.ui.components.GestureShotTracks
import com.wander.android.ui.components.player.MorphArtworkSize
import com.wander.android.ui.components.sheetGlow
import com.wander.android.ui.screens.player.ControlsDrop
import com.wander.android.ui.screens.player.CoverLedLayout
import com.wander.android.ui.screens.player.NextDrop
import com.wander.android.ui.screens.player.PanelShape
import com.wander.android.ui.screens.player.PlayerCoverOverlay
import com.wander.android.ui.screens.player.PlayerSeekBar
import com.wander.android.ui.screens.player.PlayerStatus
import com.wander.android.ui.screens.player.PlayerTitleBlock
import com.wander.android.ui.screens.player.TitleDrop
import com.wander.android.ui.screens.player.UpNextBar
import com.wander.android.ui.screens.player.WavePlace
import com.wander.android.ui.screens.player.lyrics.rememberLyricsOpening
import com.wander.android.ui.theme.WanderTheme
import kotlin.math.abs
import kotlin.math.sin

/**
 * The player on the film's clock, with its own layout, title, seek bar, lens and next-up row; only
 * the transport stands in, which needs a real player. [isMeasured] is whether the track's loudness
 * is known from the start or arrives a moment after the lens first opens.
 */
@Composable
internal fun LensShotPage(cover: Int, dark: Boolean, isMeasured: Boolean, onBarPlaced: (Rect) -> Unit) {
    WanderTheme(dynamicColor = false, darkTheme = dark) {
        // As the sheet the player lives in: its ground, and the ink that goes with it.
        Surface(color = MaterialTheme.colorScheme.background) { ShotPlayer(cover, isMeasured, onBarPlaced) }
    }
}

@Composable
private fun ShotPlayer(cover: Int, isMeasured: Boolean, onBarPlaced: (Rect) -> Unit) {
    val lens = rememberSeekLens()
    val track = GestureShotTracks[cover].copy(title = "Rouge vif", artist = "Léo")
    val song = remember { LensSong(SONG_MS, ShotRefrains, ::shotLyricAt) }
    var positionMs by remember { mutableLongStateOf(START_MS) }
    var shape by remember { mutableStateOf(ShotShape.takeIf { isMeasured }) }
    var isAsked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { positionMs += FRAME_MS } }
    LaunchedEffect(isAsked) {
        if (!isAsked) return@LaunchedEffect
        repeat(MEASURING_FRAMES) { withFrameMillis {} }
        shape = ShotShape
    }
    CoverLedLayout(
        immersive = false,
        lyricsOpening = rememberLyricsOpening(false) {},
        lens = lens,
        cover = { Artwork(track.artworkUrl, null, MorphArtworkSize, Modifier.fillMaxSize(), RectangleShape) },
        lyrics = {},
        overlay = {
            PlayerCoverOverlay(
                status = PlayerStatus(null, null, onSwapMediaType = {}, SleepTimerState.Off, onOpenJam = {}),
                onOpenLyrics = {},
                onMinimize = {},
                onOpenMenu = {},
                contentAlpha = { 1f },
                overlayAlpha = { 1f }
            )
        },
        readout = { LensReadout(lens, song) },
        panel = {
            ShotPanel(lens, track) {
                LensedSeekBar(
                    lens = lens,
                    song = song,
                    shape = shape,
                    place = WavePlace,
                    isSeekable = true,
                    calls = LensCalls(
                        playing = { positionMs.toFloat() / SONG_MS },
                        onGrab = { isAsked = true },
                        onSeek = { positionMs = (it * SONG_MS).toLong() }
                    ),
                    modifier = Modifier
                        .padding(top = 18.dp)
                        .onGloballyPositioned { onBarPlaced(it.boundsInRoot()) }
                ) {
                    PlayerSeekBar(positionMs, SONG_MS, onSeek = {}, isPlaying = true)
                }
            }
        }
    )
}

@Composable
private fun ShotPanel(lens: SeekLens, track: UnifiedTrack, seekBar: @Composable () -> Unit) {
    var height by remember { mutableIntStateOf(0) }
    Column(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { height = it.height }
            .sheetGlow(
                container = MaterialTheme.colorScheme.surfaceContainer,
                glow = MaterialTheme.colorScheme.primary,
                shape = PanelShape,
                top = { lens.open * height }
            )
            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 40.dp)
    ) {
        PlayerTitleBlock(
            shown = track,
            shownPosition = 0,
            current = track,
            artistLinked = false,
            isLiked = true,
            onToggleLike = {},
            onOpenArtist = null,
            onOpenAlbum = null,
            modifier = Modifier.clearsFor(lens, TitleDrop)
        )
        seekBar()
        StandInTransport(Modifier.padding(top = 16.dp).clearsFor(lens, ControlsDrop))
        UpNextBar(GestureShotTracks[NEXT], false, {}, Modifier.padding(top = 20.dp).clearsFor(lens, NextDrop))
    }
}

@Composable
private fun StandInTransport(modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalIconButton({}, Modifier.weight(1f).height(80.dp)) { Icon(Icons.Rounded.SkipPrevious, null) }
        FilledIconButton({}, Modifier.weight(1.6f).height(80.dp)) { Icon(Icons.Rounded.Pause, null) }
        FilledTonalIconButton({}, Modifier.weight(1f).height(80.dp)) { Icon(Icons.Rounded.SkipNext, null) }
    }
}

private const val NEXT = 4
private const val SONG_MS = 232_000L
private const val START_MS = 41_000L
private const val MEASURING_FRAMES = 45

private val ShotRefrains = listOf(Refrain(52_000, 78_000), Refrain(118_000, 146_000), Refrain(186_000, 214_000))

/** Louder in the refrains, quiet at both ends, uneven throughout: what the app measures, a hundred slices. */
private val ShotShape = TrackRelief(
    levels = List(100) { slice ->
        val ms = slice * SONG_MS / 100
        val base = when {
            slice < 5 || slice > 95 -> 0.45f
            ShotRefrains.any { ms in it.startMs..it.endMs } -> 0.9f
            else -> 0.68f
        }
        base + 0.09f * sin(slice * 1.7f) * abs(sin(slice * 0.61f))
    },
    coveredMs = SONG_MS,
    refrains = ShotRefrains
)

private val ShotLines = listOf(
    "La ville s’endort sous nos fenêtres",
    "On a gardé la lumière",
    "Un peu de rouge sur les toits",
    "Et le silence entre les phares",
    null,
    "Reste encore une minute",
    "Rouge vif, comme un départ",
    "Rouge vif, et rien ne presse"
)

private fun shotLyricAt(ms: Long): String? =
    if (ms < 12_000 || ms > 216_000) null else ShotLines[((ms - 12_000) / 6_500 % ShotLines.size).toInt()]
