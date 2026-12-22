package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.theme.heroTitleSmall

/**
 * The card's three lines. Their ink turns into the page's as the card opens under them, worked out
 * while drawing, so an opening doesn't recompose them.
 */
@Composable
internal fun DeckWordsColumn(
    words: DeckWords,
    isLive: Boolean,
    ink: Color,
    opening: () -> Float,
    modifier: Modifier = Modifier
) {
    val onPage = MaterialTheme.colorScheme.onSurface
    val colour = ColorProducer { lerp(ink, onPage, (opening() * 2f - 0.6f).coerceIn(0f, 1f)) }
    val type = MaterialTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isLive) Box(Modifier.size(8.dp).background(LiveRed, CircleShape))
            Line(words.label, type.labelLarge.copy(fontWeight = FontWeight.SemiBold), colour)
        }
        Line(words.title, type.heroTitleSmall, colour, maxLines = 2)
        Line(words.detail, type.bodyMedium, colour)
    }
}

@Composable
private fun Line(text: String, style: TextStyle, colour: ColorProducer, maxLines: Int = 1) {
    BasicText(text = text, style = style, color = colour, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** The card's own button: play it, or for a jam and the Replay, go in. */
@Composable
internal fun DeckCardButton(
    card: HomeCard,
    look: DeckLook,
    busy: DeckBusy,
    actions: DeckActions,
    onOpen: () -> Unit
) {
    when (card) {
        is HomeCard.Resume -> PlayButton(look, busy.isResuming) { actions.resume(card.session) }
        is HomeCard.Picks -> PlayButton(look, false) { actions.play(card, card.tracks, 0) }
        is HomeCard.NewAlbum -> PlayButton(look, false) { actions.play(card, card.album.tracks, 0) }
        is HomeCard.LiveJam -> WordButton(R.string.home_deck_jam_join, look, enabled = !busy.isJoining) {
            actions.join(card.jam)
        }
        is HomeCard.Replay -> WordButton(R.string.home_deck_replay_open, look, enabled = true, onOpen)
    }
}

@Composable
private fun PlayButton(look: DeckLook, isBusy: Boolean, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        enabled = !isBusy,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = look.action,
            contentColor = look.onAction,
            disabledContainerColor = look.action,
            disabledContentColor = look.onAction
        ),
        modifier = Modifier.size(56.dp)
    ) {
        if (isBusy) {
            LoadingIndicator(color = look.onAction, modifier = Modifier.size(32.dp))
        } else {
            Icon(Icons.Rounded.PlayArrow, stringResource(R.string.home_deck_play), Modifier.size(28.dp))
        }
    }
}

@Composable
private fun WordButton(label: Int, look: DeckLook, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(containerColor = look.action, contentColor = look.onAction),
        modifier = Modifier.height(48.dp)
    ) {
        Text(stringResource(label))
    }
}

/** How far into its track the other device had got. */
@Composable
internal fun DeckProgress(card: HomeCard.Resume, ink: Color) {
    val played = (card.session.positionMs / card.durationMs.toFloat()).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize().background(ink.copy(alpha = 0.28f), CircleShape)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(played).background(ink, CircleShape))
    }
}

@Composable
internal fun DeckBackButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = scheme.surfaceContainerLow.copy(alpha = 0.7f),
            contentColor = scheme.onSurface
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
    }
}

private val LiveRed = Color(0xFFEF4444)
