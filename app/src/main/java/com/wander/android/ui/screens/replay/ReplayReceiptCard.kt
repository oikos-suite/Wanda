package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplayEntry
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * The year's top songs printed as a till receipt, like Wrapped's listening receipt: a torn slip
 * of paper that feeds out of a printer slot at the top of the card, one song per line with its artist beside it and
 * the play count where the price would be, the totals, and a barcode at the foot that scans.
 *
 * Monospace on the theme's lowest surface so it reads as paper. It scrolls if the screen is short;
 * a scroll is a drag, so taps still move the story on. Under reduced motion, or while the card is
 * being shared, the slip is simply there.
 */
@Composable
internal fun ReplayReceiptCard(card: ReplayCard.Receipt) {
    val paper = MaterialTheme.colorScheme.surfaceContainerLowest
    val ink = MaterialTheme.colorScheme.onSurface
    val mono = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = ink)
    val printed = rememberPrinted()

    ReplayCardFrame(
        kicker = stringResource(R.string.replay_receipt_kicker),
        headline = stringResource(R.string.replay_receipt_headline, card.tracks.size)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .padding(top = SlotHeight / 2, start = SlotOverhang, end = SlotOverhang)
                    .clipToBounds()
                    .fillMaxWidth()
                    .graphicsLayer { translationY = -(1f - printed()) * size.height }
                    .clip(TornEdgeShape)
                    .background(paper)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SlipPaddingH, vertical = SlipPaddingV),
                verticalArrangement = Arrangement.spacedBy(LineGap)
            ) {
                Text(
                    text = stringResource(R.string.replay_receipt_header, card.year),
                    style = mono.copy(fontWeight = FontWeight.Black),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Dashes(ink.copy(alpha = DASH_ALPHA))
                card.tracks.forEachIndexed { index, entry -> SongLine(index + 1, entry, mono) }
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
                Barcode(
                    message = card.tracks.firstOrNull()?.let { splitJoinedName(it.name).first }.orEmpty(),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            // The printer's slot the slip feeds out of, drawn over its top edge.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SlotHeight)
                    .clip(RoundedCornerShape(SlotHeight / 2))
                    .background(SlotColour)
            )
        }
    }
}

/**
 * Rank, the title in bold caps with its artist after it, and the plays on the right: one printed
 * line per song, so ten songs, the totals and the barcode fit without scrolling.
 */
@Composable
private fun SongLine(rank: Int, entry: ReplayEntry, mono: TextStyle) {
    val (title, artist) = splitJoinedName(entry.name)
    val line = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(title.uppercase()) }
        if (artist.isNotEmpty()) {
            withStyle(SpanStyle(color = mono.color.copy(alpha = ARTIST_ALPHA))) { append("  $artist") }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LineGap)) {
        Text(text = "%02d".format(rank), style = mono.copy(fontWeight = FontWeight.Black))
        Text(
            text = line,
            style = mono,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(text = "%,d".format(entry.value), style = mono.copy(fontWeight = FontWeight.Black), maxLines = 1)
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
        Text(text = right, style = style.copy(fontWeight = FontWeight.Black), maxLines = 1)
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

/** A real Code 39 barcode: scan it and it reads the year's number one song. See [ReplayCode39]. */
@Composable
private fun Barcode(message: String, modifier: Modifier) {
    val widths = remember(message) { ReplayCode39.widths(message) }
    Canvas(modifier = modifier.fillMaxWidth().height(BarcodeHeight)) {
        // Black on white whatever the theme: most scanners do not read a light-on-dark code.
        drawRect(Color.White)
        // Quiet zones of ten units either side, which scanners need to find the start.
        val unit = size.width / (widths.sum() + QUIET_UNITS * 2)
        var x = QUIET_UNITS * unit
        widths.forEachIndexed { index, units ->
            if (index % 2 == 0) drawRect(Color.Black, topLeft = Offset(x, 0f), size = Size(units * unit, size.height))
            x += units * unit
        }
    }
}

/** How far the slip has fed out, 0 to 1, read in the draw phase. */
@Composable
private fun rememberPrinted(): () -> Float {
    if (LocalReducedMotion.current) return { 1f }
    val fed = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fed.animateTo(1f, tween(PRINT_MS, easing = FastOutSlowInEasing)) }
    return { fed.value }
}

private val SlotHeight = 12.dp
private val SlotOverhang = 10.dp
private val SlotColour = Color(0xFF16161A)
private val SlipPaddingH = 18.dp
private val SlipPaddingV = 22.dp
private val LineGap = 6.dp
private val DashHeight = 2.dp
private val BarcodeHeight = 56.dp
private const val DASH_ON = 10f
private const val DASH_OFF = 8f
private const val DASH_ALPHA = 0.5f
private const val ARTIST_ALPHA = 0.66f
private const val PRINT_MS = 1_400
private const val QUIET_UNITS = 10
