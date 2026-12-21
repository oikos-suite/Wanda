package com.wander.android.ui.screens.player.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.player.PlayPauseIcon
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.components.rememberPressScale
import com.wander.android.ui.screens.player.LyricsOffsetControl
import com.wander.android.ui.screens.player.SyncTypeLabel
import com.wander.android.ui.screens.player.SyncedStaticToggle

/** The controls at the foot: play, where the song is, and [timing] behind a button of its own. */
@Composable
internal fun LyricsBar(
    transport: LyricsTransport,
    timing: LyricsTiming?,
    isTuning: Boolean,
    onTune: (Boolean) -> Unit,
    bar: BarPresence,
    opening: LyricsOpening,
    modifier: Modifier = Modifier
) {
    val out = animateFloatAsState(
        targetValue = if (bar.isOut) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "lyricsBar"
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            // Gone, not only invisible: a touch where the button was is for the words.
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    if (shownBy(out, opening) > 0f) placeable.place(0, 0)
                }
            }
            .graphicsLayer {
                val shown = shownBy(out, opening)
                alpha = shown
                translationY = (1f - shown) * BarDrop.toPx()
            }
    ) {
        AnimatedVisibility(
            visible = isTuning && timing != null,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec())
        ) {
            if (timing != null) TimingControls(timing)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlayButton(transport)
            Box(Modifier.weight(1f)) { transport.seekBar() }
            if (timing != null) {
                IconToggleButton(checked = isTuning, onCheckedChange = onTune) {
                    Icon(Icons.Rounded.Tune, stringResource(R.string.lyrics_tune))
                }
            }
        }
    }
}

private fun shownBy(out: State<Float>, opening: LyricsOpening): Float =
    out.value * (opening.amount * 2f - 1f).coerceIn(0f, 1f)

@Composable
private fun TimingControls(timing: LyricsTiming) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SyncTypeLabel(timing.syncType)
        SyncedStaticToggle(showStatic = timing.isStatic, onSelect = timing.onStatic)
        LyricsOffsetControl(offsetMs = timing.offsetMs, enabled = !timing.isStatic, onAdjust = timing.onAdjust)
    }
}

@Composable
private fun PlayButton(transport: LyricsTransport) {
    val haptics = rememberHaptics()
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    FilledIconButton(
        onClick = {
            haptics.toggled(!transport.isPlaying)
            transport.onPlayPause()
        },
        shape = RoundedCornerShape(24.dp),
        interactionSource = interaction,
        modifier = Modifier
            .size(64.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
    ) {
        PlayPauseIcon(isPlaying = transport.isPlaying, isBuffering = transport.isBuffering, iconSize = 30.dp)
    }
}

private val BarDrop = 40.dp
