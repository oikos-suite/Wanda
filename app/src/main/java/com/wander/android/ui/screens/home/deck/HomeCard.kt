package com.wander.android.ui.screens.home.deck

import androidx.compose.runtime.Immutable
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.FreshAlbum
import com.wander.android.data.sources.agro.AgroHandoffState
import com.wander.android.data.sources.agro.FriendJam

/**
 * One card of the stack at the top of Home. Each is something the app already knows and used to
 * show somewhere else — a floating offer, a header button, a screen three taps away — and there is
 * no card without something real behind it.
 */
@Immutable
internal sealed interface HomeCard {
    /** Which card this is, however its content changes: the stack keeps its place by it. */
    val key: String

    /** What another device was playing, to pick up here. */
    @Immutable
    data class Resume(
        val session: AgroHandoffState,
        val deviceName: String?,
        val artworkUrl: String?,
        /** The track's length once this device has found it, else 0: a session doesn't carry it. */
        val durationMs: Long
    ) : HomeCard {
        override val key get() = "resume"
    }

    /** Home's lead shelf. */
    @Immutable
    data class Picks(val shelfTitle: String, val tracks: List<UnifiedTrack>) : HomeCard {
        override val key get() = "picks"
    }

    /** A friend's open jam. */
    @Immutable
    data class LiveJam(val jam: FriendJam) : HomeCard {
        override val key get() = "jam"
    }

    /** The last album to come into the library. */
    @Immutable
    data class NewAlbum(val album: FreshAlbum) : HomeCard {
        override val key get() = "album"
    }

    /** The year in review, in season. */
    @Immutable
    data class Replay(val year: Int, val months: List<Int>) : HomeCard {
        override val key get() = "replay"
    }
}

/** What the Replay card's page lists, read when it is opened. */
@Immutable
internal sealed interface ReplaySummary {
    data object Loading : ReplaySummary
    data object Failed : ReplaySummary

    @Immutable
    data class Ready(val album: Top?, val artist: Top?, val track: Top?) : ReplaySummary

    @Immutable
    data class Top(val name: String, val artworkUrl: String?)
}
