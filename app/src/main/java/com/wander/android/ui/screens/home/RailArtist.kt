package com.wander.android.ui.screens.home

import androidx.compose.runtime.Immutable
import com.wander.android.core.database.dao.ListenedCredit
import com.wander.android.data.repository.ArtistCredits

/**
 * One face on Home's rail of artists.
 *
 * [pageId] is what their page is opened with, so it is about this artist and not a namesake; see
 * `Routes.artist`. [followId] is Agro's id for an artist this account follows, null for one only
 * listened to. [release] is the catalogue position of a followed artist's newest release from the
 * last fortnight, or 0 when there is none, and [releaseTitle] what it is called, when the server
 * knows. [fresh] holds until the artist is opened; [turn] is true only the first time the fresh
 * face is shown, so its halo goes round once per release rather than on every visit.
 */
@Immutable
internal data class RailArtist(
    val name: String,
    val pageId: String?,
    val followId: String? = null,
    val portrait: String? = null,
    val release: Long = 0L,
    val releaseTitle: String? = null,
    val fresh: Boolean = false,
    val turn: Boolean = false
) {
    /** Who this is on the rail: a name, without regard to case, the way sources disagree on it. */
    val key: String get() = name.lowercase()
}

/**
 * The artists in [credits], heaviest first, one face each.
 *
 * A credit is folded into its lead artist ([ArtistCredits.leadName]), the name the rest of the app
 * looks songs up by: "A feat. B" is listening to A, while "Simon & Garfunkel" stays whole. The
 * page id is taken only from a credit that is the artist alone, since a duet's id names whoever
 * the source filed it under.
 */
internal fun listenedArtists(credits: List<ListenedCredit>): List<RailArtist> =
    credits
        .groupBy { ArtistCredits.leadName(it.artist).lowercase() }
        .filterKeys { it.isNotEmpty() }
        .values
        .map { group ->
            val alone = group
                .filter { ArtistCredits.leadName(it.artist).equals(it.artist.trim(), ignoreCase = true) }
                .maxByOrNull { it.lastPlayed }
            val name = ArtistCredits.leadName((alone ?: group.maxBy { it.lastPlayed }).artist)
            RailArtist(name = name, pageId = alone?.artistId) to group.sumOf { it.weight }
        }
        .sortedByDescending { (_, weight) -> weight }
        .map { (artist, _) -> artist }

/**
 * The rail: followed artists with news first, newest release first, then whoever has been
 * listened to, in [listened]'s order, then the other follows by name, [size] faces in all.
 *
 * An artist both heard and followed is one face, carrying the follow's news and the page id that
 * came with the songs, which is the source the person actually plays them from.
 */
internal fun railOrder(listened: List<RailArtist>, followed: List<RailArtist>, size: Int): List<RailArtist> {
    val follows = followed.associateBy { it.key }
    val heard = listened.map { artist ->
        follows[artist.key]?.let { it.copy(name = artist.name, pageId = artist.pageId ?: it.pageId) } ?: artist
    }
    val heardKeys = heard.mapTo(HashSet()) { it.key }
    val others = followed.filter { it.key !in heardKeys }.distinctBy { it.key }.sortedBy { it.key }
    val all = heard + others
    return (all.filter { it.fresh }.sortedByDescending { it.release } + all.filterNot { it.fresh }).take(size)
}
