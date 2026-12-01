package com.wander.android.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.topWash

/**
 * A small player drawn with the colours as they stand, pinned at the head of the appearance
 * settings so it stays in view while they are changed below it.
 *
 * The player is the screen these settings matter most for, and it is not on screen here. This
 * brings it into view: the song that is playing on a card in its cover's colours, the moving wavy
 * bar, the controls with the cookie button and a line of lyrics, swept letter by letter when that
 * setting is on. Every colour blends to its new value on the slow effects spring, so a change is
 * seen happening rather than just having happened. It plays nothing and reads only the current song.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppearancePreview(
    letterSweep: Boolean,
    viewModel: AppearancePreviewViewModel = hiltViewModel()
) {
    val track by viewModel.track.collectAsStateWithLifecycle()
    val colours = MaterialTheme.colorScheme
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Color>()
    val card by animateColorAsState(colours.primaryContainer, spec, label = "previewCard")
    val ink by animateColorAsState(colours.onPrimaryContainer, spec, label = "previewInk")
    val accent by animateColorAsState(colours.primary, spec, label = "previewAccent")
    val description = stringResource(R.string.settings_appearance_preview_description)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(colours.surface)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(CARD_RADIUS.dp))
            .background(card)
            .topWash(accent)
            .padding(16.dp)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        PreviewHeader(track, ink)
        LinearWavyProgressIndicator(
            progress = { PREVIEW_PROGRESS },
            color = accent,
            trackColor = ink.copy(alpha = TRACK_ALPHA),
            modifier = Modifier.fillMaxWidth()
        )
        PreviewControls(accent = accent, ink = ink, onAccent = colours.onPrimary)
        PreviewLyric(ink = ink, sweep = letterSweep)
    }
}

private const val CARD_RADIUS = 30
private const val PREVIEW_PROGRESS = 0.46f
private const val TRACK_ALPHA = 0.2f
