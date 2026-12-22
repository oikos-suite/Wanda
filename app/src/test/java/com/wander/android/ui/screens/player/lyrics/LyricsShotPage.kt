package com.wander.android.ui.screens.player.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsState
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.FRAME_MS
import com.wander.android.ui.components.player.MorphArtworkSize
import com.wander.android.ui.components.shotCover
import com.wander.android.ui.screens.player.CoverLedLayout
import com.wander.android.ui.screens.player.PlayerCoverOverlay
import com.wander.android.ui.screens.player.PlayerSeekBar
import com.wander.android.ui.screens.player.PlayerStatus
import com.wander.android.ui.screens.player.lens.rememberSeekLens
import com.wander.android.ui.theme.WanderTheme
import com.wander.android.ui.theme.rememberCoverLights

/** The player's own layout and lyrics, on the film's clock; only the panel stands in. */
@Composable
internal fun LyricsShotPage(cover: String, dark: Boolean) {
    WanderTheme(dynamicColor = false, darkTheme = dark) {
        var isUp by remember { mutableStateOf(false) }
        var isPlaying by remember { mutableStateOf(true) }
        var offsetMs by remember { mutableLongStateOf(0L) }
        var positionMs by remember { mutableLongStateOf(START_MS) }
        LaunchedEffect(isPlaying) { while (isPlaying) withFrameMillis { positionMs += FRAME_MS } }

        val opening = rememberLyricsOpening(isUp) { isUp = !isUp }
        val url = shotCover(cover)
        val lights = rememberCoverLights(url, fallback = listOf(MaterialTheme.colorScheme.primary))
        CoverLedLayout(
            immersive = false,
            lyricsOpening = opening,
            lens = rememberSeekLens(),
            cover = {
                Artwork(
                    url = url,
                    contentDescription = null,
                    sizeDp = MorphArtworkSize,
                    shape = RectangleShape,
                    modifier = Modifier.fillMaxSize().clickable { isUp = true }
                )
            },
            lyrics = {
                LyricsStage(
                    opening = opening,
                    song = LyricsSong("Rouge vif", "Léo", url),
                    lyrics = ShotLyrics,
                    lights = lights,
                    clock = LyricsClock({ positionMs }, offsetMs, { positionMs = it }, { offsetMs += it }),
                    transport = LyricsTransport(isPlaying, isBuffering = false, { isPlaying = !isPlaying }) {
                        PlayerSeekBar(
                            positionMs = positionMs,
                            durationMs = SONG_MS,
                            onSeek = { positionMs = it },
                            isPlaying = isPlaying,
                            inlineLabels = true
                        )
                    },
                    wordByWord = true
                )
            },
            overlay = {
                PlayerCoverOverlay(
                    status = PlayerStatus(null, null, onSwapMediaType = {}, SleepTimerState.Off, onOpenJam = {}),
                    onOpenLyrics = { isUp = true },
                    onMinimize = {},
                    onOpenMenu = {},
                    contentAlpha = { 1f },
                    overlayAlpha = { 1f }
                )
            },
            readout = {},
            panel = { StandInPanel(positionMs, isPlaying) }
        )
    }
}

@Composable
private fun StandInPanel(positionMs: Long, isPlaying: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, PanelShape)
            .padding(24.dp)
    ) {
        Text("Rouge vif", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
        Text("Léo", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PlayerSeekBar(positionMs, SONG_MS, onSeek = {}, isPlaying = isPlaying, modifier = Modifier.padding(top = 24.dp))
        Box(Modifier.height(170.dp))
    }
}

private val PanelShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
private const val SONG_MS = 60_000L
private const val START_MS = 9_300L
private const val LINE_MS = 2_700L

private val ShotLyrics = LyricsState.Present(
    LyricsData(
        trackId = "2",
        isSynced = true,
        lines = listOf(
            "La ville s’endort sous nos fenêtres",
            "On a gardé la lumière",
            "Un peu de rouge sur les toits",
            "Et le silence entre les phares",
            "",
            "Reste encore une minute",
            "Le temps que la nuit se décide",
            "Rouge vif, comme un départ",
            "Rouge vif, et rien ne presse",
            "On rentrera par le canal",
            "Les mains pleines de promesses",
            "La ville s’éveille sans un bruit",
            "On a gardé la lumière",
            "Un peu de rouge sur les toits"
        ).mapIndexed { i, text -> LyricLine(timestampMs = 5_400L + i * LINE_MS, text = text) }
    )
)
