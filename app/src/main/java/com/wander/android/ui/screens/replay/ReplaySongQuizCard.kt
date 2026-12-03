package com.wander.android.ui.screens.replay

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * "How many times did you play it?", three answers, before the number one's story tells.
 *
 * Picking an answer is the card's own tap. Once one is picked the answers stop taking taps, so the
 * next tap goes back to the story.
 */
@Composable
internal fun ReplaySongQuizCard(card: ReplayCard.SongQuiz) {
    var picked by remember(card) { mutableStateOf<Long?>(null) }

    ReplayCardFrame(
        kicker = stringResource(R.string.replay_quiz_kicker),
        headline = stringResource(R.string.replay_quiz_headline, card.title)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AnswerGap)
        ) {
            Text(
                text = card.artist,
                style = MaterialTheme.typography.titleLarge,
                color = replayMuted,
                textAlign = TextAlign.Center
            )
            card.options.forEach { option ->
                Answer(
                    plays = option,
                    state = when {
                        picked == null -> AnswerState.Open
                        option == card.plays -> AnswerState.Right
                        option == picked -> AnswerState.Wrong
                        else -> AnswerState.Other
                    },
                    onPick = { picked = option }
                )
            }
            picked?.let { choice ->
                Text(
                    text = if (choice == card.plays) {
                        stringResource(R.string.replay_quiz_right)
                    } else {
                        pluralStringResource(R.plurals.replay_quiz_wrong, card.plays.toInt(), card.plays)
                    },
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private enum class AnswerState { Open, Right, Wrong, Other }

@Composable
private fun Answer(plays: Long, state: AnswerState, onPick: () -> Unit) {
    val ink = LocalContentColor.current
    val fill by animateColorAsState(
        targetValue = if (state == AnswerState.Right) ink else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "replayQuizFill"
    )
    val text = if (state == AnswerState.Right) LocalReplayContainer.current else ink
    Text(
        text = pluralStringResource(R.plurals.replay_play_count, plays.toInt(), plays),
        style = MaterialTheme.typography.titleLargeEmphasized,
        fontWeight = FontWeight.Black,
        color = text.copy(alpha = if (state == AnswerState.Other) FADED_ALPHA else 1f),
        textAlign = TextAlign.Center,
        textDecoration = if (state == AnswerState.Wrong) TextDecoration.LineThrough else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(fill)
            .border(BorderWidth, ink.copy(alpha = BORDER_ALPHA), CircleShape)
            .clickable(enabled = state == AnswerState.Open, role = Role.Button, onClick = onPick)
            .padding(vertical = AnswerPaddingV)
    )
}

private val AnswerGap = 14.dp
private val AnswerPaddingV = 16.dp
private val BorderWidth = 2.dp
private const val BORDER_ALPHA = 0.5f
private const val FADED_ALPHA = 0.4f
