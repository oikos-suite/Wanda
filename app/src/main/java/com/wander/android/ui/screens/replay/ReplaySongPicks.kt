package com.wander.android.ui.screens.replay

import com.wander.android.data.replay.ReplayCue
import com.wander.android.data.replay.ReplayReport
import com.wander.android.data.replay.ReplaySong

/**
 * The song under each card.
 *
 * A card about a song plays that song, and a card about an artist plays their top song. Every
 * other card lets the song already playing run on, so a song is heard for a few cards rather than
 * cut after one; only when nothing plays does it start one of the year's top songs, walking down
 * them so the story does not loop on number one. The quiz is silent so it does not give the
 * answer's song away twice, and the outro and the time machine are quiet.
 */
internal fun songFor(card: ReplayCard, report: ReplayReport, position: Int): ReplayCue = when (card) {
    is ReplayCard.FirstSong -> ReplayCue(ReplaySong(card.play.title, card.play.artist))
    is ReplayCard.ArtistPack -> ReplayCue(card.cards.firstOrNull()?.let { ReplaySong(it.topTrack, it.name) })
    is ReplayCard.SongStory -> ReplayCue(ReplaySong(card.story.title, card.story.artist))
    is ReplayCard.TopSong -> ReplayCue(ReplaySong(card.title, card.artist))
    is ReplayCard.TopArtistReveal -> ReplayCue(
        report.highlights?.artists?.firstOrNull { it.name == card.name }?.let { ReplaySong(it.topTrack, it.name) }
    )
    is ReplayCard.Circle -> ReplayCue(
        card.circle.anthemTitle?.let { title -> card.circle.anthemArtist?.let { ReplaySong(title, it) } }
    )
    is ReplayCard.SongQuiz, is ReplayCard.Outro, is ReplayCard.Silence, is ReplayCard.TimeMachine ->
        ReplayCue(null)
    is ReplayCard.Receipt, is ReplayCard.Poster -> ReplayCue(topSong(report, 0), keepsCurrent = true)
    else -> ReplayCue(topSong(report, 1 + position % ROTATION), keepsCurrent = true)
}

private fun topSong(report: ReplayReport, rank: Int): ReplaySong? =
    report.topTracks.getOrNull(rank)?.let { entry ->
        val (title, artist) = splitJoinedName(entry.name)
        ReplaySong(title, artist).takeIf { artist.isNotEmpty() }
    }

/** How far down the top songs the number cards reach. */
private const val ROTATION = 5
