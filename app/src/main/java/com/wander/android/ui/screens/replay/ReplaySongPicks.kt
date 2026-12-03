package com.wander.android.ui.screens.replay

import com.wander.android.data.replay.ReplayReport
import com.wander.android.data.replay.ReplaySong

/**
 * The song under each card.
 *
 * A card about a song plays that song; a card about an artist plays their top song; the cards
 * about numbers walk down the year's top songs, so the story does not loop on number one. The quiz
 * is silent so it does not give the answer's song away twice, the genres card waits for a tap, and
 * the outro and the time machine are quiet.
 */
internal fun songFor(card: ReplayCard, report: ReplayReport, position: Int): ReplaySong? = when (card) {
    is ReplayCard.FirstSong -> ReplaySong(card.play.title, card.play.artist)
    is ReplayCard.ArtistPack -> card.cards.firstOrNull()?.let { ReplaySong(it.topTrack, it.name) }
    is ReplayCard.SongStory -> ReplaySong(card.story.title, card.story.artist)
    is ReplayCard.TopSong -> ReplaySong(card.title, card.artist)
    is ReplayCard.Circle -> card.circle.anthemTitle?.let { title ->
        card.circle.anthemArtist?.let { ReplaySong(title, it) }
    }
    is ReplayCard.Receipt, is ReplayCard.Poster -> topSong(report, 0)
    is ReplayCard.SongQuiz, is ReplayCard.Genres, is ReplayCard.Outro, is ReplayCard.Silence,
    is ReplayCard.TimeMachine -> null
    else -> topSong(report, 1 + position % ROTATION)
}

/** A card about one song, whose song cuts in even before the one playing has had its time. */
internal fun ReplayCard.isAboutASong(): Boolean =
    this is ReplayCard.FirstSong || this is ReplayCard.SongStory || this is ReplayCard.TopSong

private fun topSong(report: ReplayReport, rank: Int): ReplaySong? =
    report.topTracks.getOrNull(rank)?.let { entry ->
        val (title, artist) = splitJoinedName(entry.name)
        ReplaySong(title, artist).takeIf { artist.isNotEmpty() }
    }

/** How far down the top songs the number cards reach. */
private const val ROTATION = 5
