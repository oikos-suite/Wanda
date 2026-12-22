package com.wander.android.ui.screens.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.screens.player.lens.LensReadout
import com.wander.android.ui.screens.player.lens.LensSong
import com.wander.android.ui.screens.player.lens.SeekLens
import com.wander.android.ui.screens.player.lens.rememberSeekLens
import com.wander.android.ui.screens.player.lyrics.LyricsOpening
import com.wander.android.ui.screens.player.relief.rememberTrackSound

/**
 * The Now Playing layout: the cover is the screen's top, edge to edge and up behind the status bar,
 * with the two buttons and the lyrics pill floating on it; a rounded panel overlaps its foot and
 * holds every control.
 *
 * [immersive] is the "cover fills the screen" setting: the cover then runs all the way down behind
 * a translucent panel instead of ending on a solid one. Everything else is the same layout — one
 * set of controls, one set of gestures — so the setting changes how much of the picture shows, not
 * where anything is.
 *
 * Measured rather than proportioned: the panel takes the height its contents (and the bottom
 * inset) need, the cover takes the rest plus [PanelOverlap] to run on under the panel's corners,
 * and the overlay is fitted to exactly the visible part. A fixed fraction would leave a gap above
 * the panel on a tall phone or bury the transport on a short one.
 *
 * @param artworkSlot fills the cover. The player sheet passes one that only reserves and reports
 *   the space, since it draws the single cover that travels from the docked strip; without one this
 *   draws its own.
 * @param artworkModifier the sheet's drag-to-skip, applied to the cover so the gesture lives on the
 *   artwork it moves.
 */
@Composable
internal fun CoverLedPlayerLayout(
    immersive: Boolean,
    playerConnection: PlayerConnection,
    viewModel: NowPlayingViewModel,
    state: PlaybackState,
    track: UnifiedTrack,
    previewIndex: Int?,
    isLiked: Boolean,
    status: PlayerStatus,
    onOpenArtist: ((String, String?) -> Unit)?,
    onOpenAlbum: ((String) -> Unit)?,
    onOpenQueue: () -> Unit,
    onMinimize: () -> Unit,
    onOpenMenu: () -> Unit,
    lyricsOpening: LyricsOpening,
    lyrics: @Composable () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSpeedPitch: () -> Unit,
    contentAlpha: () -> Float,
    overlayAlpha: () -> Float,
    artworkModifier: Modifier,
    artworkSlot: (@Composable (url: String?, contentDescription: String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val lens = rememberSeekLens()
    val sound = rememberTrackSound(viewModel, track, state.durationMs)
    val scrubLyricAt = rememberScrubLyricLookup(viewModel, track.id)
    val song = remember(sound, scrubLyricAt, state.durationMs) {
        LensSong(state.durationMs, sound.refrains, scrubLyricAt)
    }
    val cover: @Composable () -> Unit = {
        PlayerCover(
            track = track,
            shown = state.shownTrack ?: track,
            isLiked = isLiked,
            onLike = viewModel::like,
            onOpenLyrics = onOpenLyrics,
            onOpenSpeedPitch = onOpenSpeedPitch,
            artworkModifier = artworkModifier,
            artworkSlot = artworkSlot
        )
    }
    val overlay: @Composable () -> Unit = {
        PlayerCoverOverlay(
            status = status,
            onOpenLyrics = onOpenLyrics,
            onMinimize = onMinimize,
            onOpenMenu = onOpenMenu,
            contentAlpha = contentAlpha,
            overlayAlpha = overlayAlpha
        )
    }
    val panel: @Composable () -> Unit = {
        PlayerControlsPanel(
            translucent = immersive,
            playerConnection = playerConnection,
            viewModel = viewModel,
            state = state,
            track = track,
            previewIndex = previewIndex,
            isLiked = isLiked,
            lens = lens,
            sound = sound,
            song = song,
            onOpenArtist = onOpenArtist,
            onOpenAlbum = onOpenAlbum,
            onOpenQueue = onOpenQueue,
            contentAlpha = contentAlpha
        )
    }

    CoverLedLayout(
        immersive = immersive,
        lyricsOpening = lyricsOpening,
        lens = lens,
        cover = cover,
        // Leaves with the rest as the sheet goes down, and the travelling cover shows from under it.
        lyrics = { Box(Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha() }) { lyrics() } },
        overlay = overlay,
        readout = { LensReadout(lens, song) },
        panel = panel,
        modifier = modifier
    )
}

/**
 * Panel first, at the height it needs; the overlay gets exactly what is left above it, and the
 * cover that plus [PanelOverlap] — or the whole height when [immersive]. As the lyrics open over
 * the cover, the panel slides off the foot of the screen and the overlay fades from the top of it.
 * The lens's readout stands between the cover and the panel, whose seek bar the lens is.
 */
@Composable
internal fun CoverLedLayout(
    immersive: Boolean,
    lyricsOpening: LyricsOpening,
    lens: SeekLens,
    cover: @Composable () -> Unit,
    lyrics: @Composable () -> Unit,
    overlay: @Composable () -> Unit,
    readout: @Composable () -> Unit,
    panel: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val lyricsWhileShown: @Composable () -> Unit = { if (lyricsOpening.isShown) lyrics() }
    val readoutWhileShown: @Composable () -> Unit = { if (lens.isShown) readout() }
    Layout(
        contents = listOf(cover, lyricsWhileShown, overlay, readoutWhileShown, panel),
        modifier = modifier.fillMaxSize(),
        measurePolicy = remember(immersive, lyricsOpening, lens) {
            coverLedMeasurePolicy(immersive, lyricsOpening, lens)
        }
    )
}

private fun coverLedMeasurePolicy(immersive: Boolean, lyricsOpening: LyricsOpening, lens: SeekLens) =
    MultiContentMeasurePolicy { measurables, constraints ->
        val (coverMeasurables, lyricsMeasurables, overlayMeasurables) = measurables
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val panelPlaceable = measurables.last().single()
            .measure(Constraints(minWidth = width, maxWidth = width, maxHeight = height))
        val visibleHeight = (height - panelPlaceable.height).coerceAtLeast(0)
        val coverHeight = if (immersive) height else (visibleHeight + PanelOverlap.roundToPx()).coerceAtMost(height)
        lyricsOpening.coverHeight = coverHeight
        val coverPlaceable = coverMeasurables.single().measure(Constraints.fixed(width, coverHeight))
        val lyricsPlaceable = lyricsMeasurables.firstOrNull()?.measure(Constraints.fixed(width, height))
        val readoutPlaceable = measurables[READOUT].firstOrNull()?.measure(Constraints.fixed(width, height))
        val overlayPlaceable = overlayMeasurables.single().measure(Constraints.fixed(width, visibleHeight))
        layout(width, height) {
            // In this order on purpose: the panel is drawn over the foot of the cover it overlaps.
            coverPlaceable.place(0, 0)
            lyricsPlaceable?.place(0, 0)
            if (!lyricsOpening.isUnderWay) {
                overlayPlaceable.placeWithLayer(0, 0) {
                    alpha = (1f - maxOf(lyricsOpening.amount, lens.open) / OVERLAY_GONE_AT).coerceAtLeast(0f)
                }
            }
            readoutPlaceable?.place(0, 0)
            if (!lyricsOpening.isWhole) {
                panelPlaceable.placeWithLayer(0, height - panelPlaceable.height) {
                    translationY = lyricsOpening.amount * panelPlaceable.height
                }
            }
        }
    }

/**
 * The cover itself: the artwork (or the sheet's slot for it), with the double-tap heart over it and
 * the cover's own gestures on it.
 */
@Composable
private fun PlayerCover(
    track: UnifiedTrack,
    /** What the cover draws: a radio station's current song; [track] is what a like acts on. */
    shown: UnifiedTrack,
    isLiked: Boolean,
    onLike: (UnifiedTrack) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSpeedPitch: () -> Unit,
    artworkModifier: Modifier,
    artworkSlot: (@Composable (url: String?, contentDescription: String) -> Unit)?
) {
    // `pointerInput` is keyed on the like state, which outlives every recomposition, and the
    // lambdas the screen passes are fresh each time — so the gestures read the current callbacks
    // through these rather than capturing the ones that existed when the detector started.
    val openLyrics by rememberUpdatedState(onOpenLyrics)
    val openSpeedPitch by rememberUpdatedState(onOpenSpeedPitch)
    val doubleTapLike = rememberCoverDoubleTapLike(track, isLiked, onLike)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(artworkModifier)
            // One tap shows the lyrics, two like, a long press opens speed and pitch. Controls
            // drawn over the cover take their own touches; only bare cover reaches this.
            .coverTapGestures(doubleTapLike, onTap = { openLyrics() }, onLongPress = { openSpeedPitch() })
    ) {
        if (artworkSlot != null) {
            artworkSlot(shown.artworkUrl, shown.title)
        } else {
            Artwork(
                url = shown.artworkUrl,
                contentDescription = shown.title,
                sizeDp = OwnArtworkSize,
                shape = RectangleShape,
                crossfade = true,
                modifier = Modifier.fillMaxSize()
            )
        }
        CoverHeartOverlay(doubleTapLike)
    }
}

/** Which of the layout's contents the lens's readout is. */
private const val READOUT = 3

/** How far open the lyrics, or the lens, are when nothing is left of what floats on the cover. */
internal const val OVERLAY_GONE_AT = 0.3f

/** Decode size for the cover this draws itself when no slot is passed; see [Artwork]. */
private val OwnArtworkSize = 360.dp
