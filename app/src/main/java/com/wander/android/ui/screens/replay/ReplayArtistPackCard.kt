package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

/**
 * The top artists as a pack of cards, opened from number five down to number one.
 *
 * A tap on the top card turns it over; another tap puts it away and shows the next. The taps are
 * the card's own (a click consumes the pointer), so they never also move the story on. Once
 * number one is turned over the card stops taking taps, and the next tap goes back to the story.
 */
@Composable
internal fun ReplayArtistPackCard(card: ReplayCard.ArtistPack, artwork: ReplayArtwork) {
    // Number five first, so the pack ends on number one.
    val order = remember(card) { card.cards.withIndex().reversed() }
    var opened by remember(card) { mutableIntStateOf(0) }
    val turn = remember(card) { Animatable(0f) }
    val flipped = turn.targetValue == HALF_CIRCLE
    val reduced = LocalReducedMotion.current
    val spec: FiniteAnimationSpec<Float> =
        if (reduced) snap() else MaterialTheme.motionScheme.slowSpatialSpec()
    val scope = rememberCoroutineScope()
    val isLast = opened == order.lastIndex

    ReplayCardFrame(
        kicker = stringResource(R.string.replay_pack_kicker),
        headline = pluralStringResource(R.plurals.replay_pack_headline, order.size, order.size)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(HintGap)
        ) {
            Box(contentAlignment = Alignment.Center) {
                // The cards still in the pack, fanned behind the one on top.
                for (depth in order.lastIndex - opened downTo 1) PackBack(depth)
                val (index, artist) = order[opened]
                ReplayTradingCard(
                    card = artist,
                    rank = index + 1,
                    artUrl = artwork.artist(artist.name),
                    turn = { turn.value },
                    modifier = Modifier.clickable(
                        enabled = !(isLast && flipped),
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.replay_pack_turn),
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        scope.launch {
                            if (!flipped) {
                                turn.animateTo(HALF_CIRCLE, spec)
                            } else {
                                // The next card arrives face up rather than turning back round.
                                opened++
                                turn.snapTo(0f)
                            }
                        }
                    }
                )
            }
            Text(
                text = stringResource(
                    if (isLast && flipped) R.string.replay_pack_done else R.string.replay_pack_hint
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = replayMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** A card still face down in the pack, offset and tilted by how deep it sits. */
@Composable
private fun PackBack(depth: Int) {
    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = depth * FanStep.toPx()
                translationY = -depth * FanStep.toPx()
                rotationZ = depth * FAN_TILT
            }
    ) {
        ReplayCardBackside()
    }
}

private val HintGap = 16.dp
private val FanStep = 6.dp
private const val FAN_TILT = 3f
private const val HALF_CIRCLE = 180f
