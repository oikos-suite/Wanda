package com.wander.android.data.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.wander.android.R
import java.time.LocalDate

/** What kind of record a release is, and how its notification names it. */
internal enum class ReleaseKind(@param:StringRes val announcement: Int) {
    ALBUM(R.string.notif_release_new_album),
    EP(R.string.notif_release_new_ep),
    SINGLE(R.string.notif_release_new_single)
}

/** A record a followed artist put out, with the day it came out. */
@Immutable
internal data class ArtistRelease(
    val id: String,
    /** The follow this belongs to, as Agro names it. */
    val artistId: String,
    val artist: String,
    /** The artist's id at a source, such as `ytm:UC…`, when the follow knows one. */
    val artistSourceId: String?,
    val title: String,
    val kind: ReleaseKind,
    val releasedOn: LocalDate,
    val artworkUrl: String?
)
