package com.wander.android.ui.screens.home.deck

import android.icu.text.ListFormatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.repository.FreshAlbum
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The three lines a card is read by: what it is, its name, and what is inside. */
@Immutable
internal data class DeckWords(val label: String, val title: String, val detail: String)

@Composable
internal fun deckWords(card: HomeCard): DeckWords = when (card) {
    is HomeCard.Resume -> DeckWords(
        label = card.deviceName?.let { stringResource(R.string.home_deck_resume_from, it) }
            ?: stringResource(R.string.home_deck_resume),
        title = card.session.trackTitle,
        detail = (card.durationMs - card.session.positionMs).takeIf { card.durationMs > 0L && it > 0L }
            ?.let { stringResource(R.string.home_deck_resume_left, card.session.artistName, clock(it)) }
            ?: card.session.artistName
    )
    is HomeCard.Picks -> DeckWords(
        label = card.shelfTitle,
        title = stringResource(picksTitle(LocalTime.now())),
        detail = stringResource(
            R.string.home_deck_two_counts,
            pluralStringResource(R.plurals.home_deck_songs, card.tracks.size, card.tracks.size),
            card.tracks.distinctBy { it.artist }.size.let { pluralStringResource(R.plurals.home_deck_artists, it, it) }
        )
    )
    is HomeCard.LiveJam -> DeckWords(
        label = stringResource(R.string.home_deck_live),
        title = stringResource(R.string.home_deck_jam_of, card.jam.host),
        detail = ListFormatter.getInstance().format(card.jam.members).let { names ->
            card.jam.nowPlayingTitle?.let { stringResource(R.string.home_deck_jam_playing, names, it) } ?: names
        }
    )
    is HomeCard.NewAlbum -> DeckWords(
        label = addedLabel(card.album),
        title = card.album.title,
        detail = card.album.artist
    )
    is HomeCard.Replay -> DeckWords(
        label = stringResource(R.string.home_deck_replay_label, card.year),
        title = stringResource(R.string.home_deck_replay_title),
        detail = card.months.sum().let { pluralStringResource(R.plurals.home_deck_replay_plays, it, it) }
    )
}

@Composable
private fun addedLabel(album: FreshAlbum): String {
    val zone = ZoneId.systemDefault()
    val day = Instant.ofEpochMilli(album.addedAt).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(day, LocalDate.now(zone)).toInt()
    val added = when {
        days <= 0 -> stringResource(R.string.home_deck_added_today)
        days == 1 -> stringResource(R.string.home_deck_added_yesterday)
        else -> pluralStringResource(R.plurals.home_deck_added_days, days, days)
    }
    if (album.source != SourceType.NAVIDROME) return added
    return stringResource(R.string.home_deck_added_on_server, added)
}

private fun picksTitle(time: LocalTime): Int = when (time.hour) {
    in 5..11 -> R.string.home_deck_picks_morning
    in 12..17 -> R.string.home_deck_picks_afternoon
    else -> R.string.home_deck_picks_evening
}

internal fun clock(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
