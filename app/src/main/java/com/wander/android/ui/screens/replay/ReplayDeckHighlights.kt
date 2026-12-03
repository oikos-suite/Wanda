package com.wander.android.ui.screens.replay

import com.wander.android.data.replay.ReplayReport
import kotlin.math.roundToLong

// The deck's richer cards, each built only when the report holds what it needs: a server without
// `replay.highlights` or a recap saved before these cards existed shows the older cards instead.

/** Teasers need the song and album counts, which only the highlights carry. */
internal fun teasersCard(report: ReplayReport): ReplayCard.Teasers? =
    report.highlights?.takeIf { it.totalTracks > 0 }?.let {
        ReplayCard.Teasers(report.totalArtists, it.totalTracks, it.totalAlbums)
    }

/** The pack of artist cards where the highlights have them, else the plain top artists. */
internal fun artistsCard(report: ReplayReport): ReplayCard? {
    val pack = report.highlights?.artists.orEmpty()
    return when {
        pack.isNotEmpty() -> ReplayCard.ArtistPack(pack)
        report.topArtists.isNotEmpty() ->
            ReplayCard.TopArtists(report.topArtists.take(TOP_ARTISTS), report.totalArtists)
        else -> null
    }
}

/**
 * The quiz and the number one's story where the highlights have them, else the plain top song.
 *
 * The quiz is skipped for a song played only a handful of times: three guesses around "twice"
 * cannot be told apart, and a quiz with one obvious answer is not one.
 */
internal fun songCards(report: ReplayReport): List<ReplayCard> {
    val highlights = report.highlights
    val top = highlights?.tracks?.firstOrNull()
    if (highlights == null || top == null) {
        return listOfNotNull(
            report.topTracks.firstOrNull()?.let { entry ->
                val (title, artist) = splitJoinedName(entry.name)
                ReplayCard.TopSong(title, artist, entry.value)
            }
        )
    }
    val story = ReplayCard.SongStory(top, highlights.tracks.drop(1).take(RUNNERS_UP))
    val quiz = ReplayCard.SongQuiz(top.title, top.artist, top.plays, quizOptions(top.plays))
    return if (top.plays < QUIZ_MIN_PLAYS) listOf(story) else listOf(quiz, story)
}

/**
 * Three answers: the true count, one well under it and one well over.
 *
 * Where the true one sits rotates with the count itself, so it is not always in the middle, and
 * the same recap always asks the same question.
 */
internal fun quizOptions(plays: Long): List<Long> {
    val lower = (plays * QUIZ_LOWER).roundToLong()
    val higher = (plays * QUIZ_HIGHER).roundToLong()
    val options = listOf(lower, plays, higher)
    val shift = (plays % options.size).toInt()
    return options.drop(shift) + options.take(shift)
}

/** A receipt of a few lines is not one; it needs at least [RECEIPT_MIN] songs. */
internal fun receiptCard(report: ReplayReport): ReplayCard.Receipt? {
    if (report.topTracks.size < RECEIPT_MIN) return null
    return ReplayCard.Receipt(
        year = report.year,
        tracks = report.topTracks.take(RECEIPT_MAX),
        totalPlays = report.totalPlays,
        totalMinutes = report.totalMinutes
    )
}

/**
 * Long enough to read a headline, a number and the list under it without holding the screen.
 * 5s proved too quick for the list cards.
 */
internal const val DEFAULT_CARD_MS = 8_000

/** A card asking for a tap: long enough to choose without holding the screen. */
internal const val INTERACTIVE_CARD_MS = 16_000

/** A card with twenty lines on it. */
internal const val LONG_CARD_MS = 12_000

private const val RUNNERS_UP = 4
private const val QUIZ_MIN_PLAYS = 6
private const val QUIZ_LOWER = 0.6
private const val QUIZ_HIGHER = 1.6
private const val RECEIPT_MIN = 5
private const val RECEIPT_MAX = 20
