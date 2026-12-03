package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.ui.theme.LocalReducedMotion

// The cards that are one big number: a headline, the number glowing in the middle of the screen,
// and one sentence under it.

/** « Ton temps d'écoute »: the minutes, and where they stand on the server when it says. */
@Composable
internal fun ReplayMinutesCard(card: ReplayCard.Minutes) {
    ReplayCardFrame(headline = stringResource(R.string.replay_minutes_headline), centred = true) {
        CountUpNumber(card.minutes, grouped = true)
        val line = if (card.percentile != null) {
            emphasised(
                pluralStringResource(R.plurals.replay_minutes_standing, card.cohortSize),
                stringResource(R.string.replay_percent, card.percentile),
                "%,d".format(card.cohortSize)
            )
        } else {
            AnnotatedString(pluralStringResource(R.plurals.replay_minutes_detail, card.plays.toInt(), card.plays))
        }
        Text(text = line, style = ReplayBody, color = LocalContentColor.current)
    }
}

/** « Ton année musicale »: the year the middle of the listening came out, and its decade. */
@Composable
internal fun ReplayEraCard(card: ReplayCard.Era) {
    val decade = card.decades.maxBy { it.value }.name
    ReplayCardFrame(headline = stringResource(R.string.replay_era_headline), centred = true) {
        CountUpNumber(card.medianYear.toLong(), grouped = false)
        Text(
            text = emphasised(
                stringResource(R.string.replay_era_line),
                card.medianYear.toString(),
                decade
            ),
            style = ReplayBody,
            color = LocalContentColor.current
        )
    }
}

/** A number that counts up to itself, glowing, or simply is itself when motion is off. */
@Composable
private fun CountUpNumber(target: Long, grouped: Boolean) {
    val reduced = LocalReducedMotion.current
    var started by remember { mutableIntStateOf(0) }
    LaunchedEffect(target) { started = target.toInt() }
    val shown by animateIntAsState(
        targetValue = if (reduced) target.toInt() else started,
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "replayCountUp"
    )
    val value = if (reduced) target else shown.toLong()
    Text(
        text = if (grouped) "%,d".format(value) else value.toString(),
        style = ReplayBigNumber.replayGlow(LocalContentColor.current),
        maxLines = 1,
        // Poster-sized for a four-digit number, stepping down so a six-digit one still fits.
        autoSize = TextAutoSize.StepBased(minFontSize = MinNumber, maxFontSize = MaxNumber),
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * [template] with `%1$s`, `%2$s`… replaced by [values] set in bold, the way Wrapped sets the
 * figures inside its sentences.
 */
internal fun emphasised(template: String, vararg values: String): AnnotatedString = buildAnnotatedString {
    var rest = template
    while (rest.isNotEmpty()) {
        val match = Placeholder.find(rest)
        if (match == null) {
            append(rest)
            break
        }
        append(rest.substring(0, match.range.first))
        val value = values.getOrNull(match.groupValues[1].toInt() - 1).orEmpty()
        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append(value) }
        rest = rest.substring(match.range.last + 1)
    }
}

private val Placeholder = Regex("%(\\d)\\\$s")
private val MinNumber = 48.sp
private val MaxNumber = 104.sp
