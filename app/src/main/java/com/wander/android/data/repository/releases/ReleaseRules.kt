package com.wander.android.data.repository.releases

import com.wander.android.data.model.ReleaseKind
import com.wander.android.data.repository.TrackNormalizer
import com.wander.android.data.sources.deezer.DeezerRecord
import java.time.LocalDate

/**
 * What counts as new music, kept free of Android and the network so it can be tested on its own.
 *
 * A date alone is not enough. Labels deliver old records again, as remasters, anniversary editions,
 * seasonal repackagings or the very same album under a new number, each dated the day it was delivered.
 */
internal object ReleaseRules {

    /** One record however many times it is delivered. An album is not its lead single, though they share a title. */
    data class RecordKey(val kind: ReleaseKind, val title: String)

    /**
     * The records of [discography] that came out between [since] and [today] and are not an old one
     * delivered again. [known] are this artist's records already looked at.
     *
     * Anything dated after [today] waits for its day.
     */
    fun candidates(
        discography: List<DeezerRecord>,
        since: LocalDate,
        today: LocalDate,
        known: Set<RecordKey> = emptySet()
    ): List<DeezerRecord> {
        // The first delivery of each title. The clean and explicit versions of one album are two
        // records out the same day, and an album delivered again next month is a third.
        val first = discography.groupBy(::keyOf)
            .mapValues { (_, copies) -> copies.minWith(compareBy({ it.releasedOn }, { it.id.length }, { it.id })).id }
        return discography.filter { record ->
            val key = keyOf(record)
            key != null &&
                record.releasedOn in since..today &&
                !REISSUE.containsMatchIn(record.title) &&
                key !in known &&
                first[key] == record.id
        }
    }

    /**
     * Whether a record out on [releasedOn] holds anything newly recorded, going by the year inside
     * each track's ISRC. Every code years older than the record means old songs in a new sleeve.
     *
     * One year of slack: a December session often comes out the next spring. No readable code at
     * all proves nothing, and the record is believed.
     */
    fun hasNewRecordings(codes: List<String>, releasedOn: LocalDate): Boolean {
        val years = codes.mapNotNull { yearOf(it, releasedOn.year) }
        return years.isEmpty() || years.max() >= releasedOn.year - 1
    }

    private fun keyOf(record: DeezerRecord): RecordKey? =
        kindOf(record)?.let { RecordKey(it, titleKey(record.title)) }

    /** Null for a compilation, which is old songs by definition, and for a type not known here. */
    fun kindOf(record: DeezerRecord): ReleaseKind? = when (record.type) {
        "album" -> ReleaseKind.ALBUM
        "ep" -> ReleaseKind.EP
        "single" -> ReleaseKind.SINGLE
        else -> null
    }

    /**
     * One title however it was typed. "(Explicit)" and "(2011 Remaster)" are set aside; "Remix",
     * "Live" or "Deluxe" are kept, since those are records of their own.
     */
    fun titleKey(title: String): String {
        val key = (listOf(TrackNormalizer.normalizeTitle(title)) + TrackNormalizer.variantsOf(title).sorted())
            .filter { it.isNotEmpty() }
            .joinToString("|")
        // A title of nothing but punctuation is still a title.
        return key.ifEmpty { title.trim().lowercase() }
    }

    /** `FR-Z03-24-00212` was assigned in 2024. The year has two digits, so [releaseYear] picks the century. */
    private fun yearOf(code: String, releaseYear: Int): Int? {
        val digits = ISRC.matchEntire(code.replace("-", "").uppercase())?.groupValues?.get(1)?.toInt() ?: return null
        val century = releaseYear - releaseYear % CENTURY
        return if (century + digits <= releaseYear + 1) century + digits else century - CENTURY + digits
    }

    private const val CENTURY = 100

    private val ISRC = Regex("""[A-Z]{2}[A-Z0-9]{3}(\d{2})\d{5}""")

    private val REISSUE = Regex(
        """\bremaster|\breissue|\bre-issue|\bréédition|\banniversary (edition|deluxe|remix|version)|""" +
            """\bédition (du )?\S* ?anniversaire|\bgreatest hits\b|\b(the )?(very )?best of\b""",
        RegexOption.IGNORE_CASE
    )
}
