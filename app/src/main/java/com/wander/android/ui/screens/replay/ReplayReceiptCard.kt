package com.wander.android.ui.screens.replay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * The year's top songs printed as a till receipt: one line each, the play count where the price
 * would be, the totals at the bottom.
 *
 * On a slip of the theme's lowest surface, in monospace, so it reads as paper. It scrolls if the
 * screen is short; a scroll is a drag, so taps still move the story on.
 */
@Composable
internal fun ReplayReceiptCard(card: ReplayCard.Receipt) {
    val paper = MaterialTheme.colorScheme.surfaceContainerLowest
    val ink = MaterialTheme.colorScheme.onSurface
    val mono = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = ink)

    ReplayCardFrame(
        kicker = stringResource(R.string.replay_receipt_kicker),
        headline = stringResource(R.string.replay_receipt_headline, card.tracks.size)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SlipShape)
                .background(paper)
                .verticalScroll(rememberScrollState())
                .padding(SlipPadding),
            verticalArrangement = Arrangement.spacedBy(LineGap)
        ) {
            Text(
                text = stringResource(R.string.replay_receipt_header, card.year),
                style = mono.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Dashes(ink.copy(alpha = DASH_ALPHA))
            card.tracks.forEachIndexed { index, entry ->
                Line(
                    left = stringResource(R.string.replay_receipt_line, index + 1, entry.name),
                    right = "%,d".format(entry.value),
                    style = mono
                )
            }
            Dashes(ink.copy(alpha = DASH_ALPHA))
            Line(stringResource(R.string.replay_receipt_plays), "%,d".format(card.totalPlays), mono)
            Line(stringResource(R.string.replay_receipt_minutes), "%,d".format(card.totalMinutes), mono)
            Dashes(ink.copy(alpha = DASH_ALPHA))
            Text(
                text = stringResource(R.string.replay_receipt_thanks),
                style = mono.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun Line(left: String, right: String, style: TextStyle) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LineGap)) {
        Text(
            text = left,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(text = right, style = style.copy(fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun Dashes(colour: Color) {
    Canvas(modifier = Modifier.fillMaxWidth().height(DashHeight)) {
        drawLine(
            color = colour,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_ON, DASH_OFF))
        )
    }
}

private val SlipShape = RoundedCornerShape(6.dp)
private val SlipPadding = 16.dp
private val LineGap = 6.dp
private val DashHeight = 2.dp
private const val DASH_ON = 10f
private const val DASH_OFF = 8f
private const val DASH_ALPHA = 0.5f
