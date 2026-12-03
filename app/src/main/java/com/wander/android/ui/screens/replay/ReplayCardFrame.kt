package com.wander.android.ui.screens.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The shared chrome every card sits in: a centred headline in the card's accent and the card's own
 * content under it, each rising into place a beat after the last. A card that leads with a picture
 * passes no headline and sets its own.
 *
 * [centred] cards are a headline and a number, and sit in the middle of the screen as one group;
 * the others hang from the top so a list has the room.
 *
 * Transparent on purpose: the background is the scaffold's and the aurora's. It is also the only
 * place the story's padding is decided, so a card cannot accidentally run under the status bar.
 */
@Composable
internal fun ReplayCardFrame(
    headline: String?,
    modifier: Modifier = Modifier,
    centred: Boolean = false,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            // `RailClearance` is on top of the inset so a card never collides with the rail and
            // controls the story draws in the same space; `PillClearance` likewise at the foot.
            .safeDrawingPadding()
            .padding(
                start = FrameGutter,
                end = FrameGutter,
                top = FramePadding + RailClearance,
                bottom = FramePadding + PillClearance
            ),
        verticalArrangement = if (centred) {
            Arrangement.spacedBy(HeadlineGap, Alignment.CenterVertically)
        } else {
            Arrangement.spacedBy(HeadlineGap)
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (headline != null) {
            Text(
                text = headline,
                style = ReplayHeadline,
                modifier = Modifier.fillMaxWidth().padding(top = if (centred) 0.dp else HeadlineTop).replayRise(0)
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().replayRise(1),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

private val FrameGutter = 24.dp
private val FramePadding = 24.dp

/** The rail and the year picker the story screen draws at the top of the same space. */
private val RailClearance = 56.dp

/** The "now playing" pill and the "Agro Replay" line under it, at the foot of every card. */
private val PillClearance = 72.dp

/** Lists start a little way down, under the aurora's brightest part. */
private val HeadlineTop = 40.dp
private val HeadlineGap = 20.dp
