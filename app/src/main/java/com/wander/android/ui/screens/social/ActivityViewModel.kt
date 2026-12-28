package com.wander.android.ui.screens.social

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.R
import com.wander.android.core.network.userMessageRes
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.ArtistRelease
import com.wander.android.data.repository.DropsRepository
import com.wander.android.data.repository.releases.ArtistReleaseRepository
import com.wander.android.data.sources.agro.AgroDrop
import com.wander.android.data.sources.agro.AgroFeedApi
import com.wander.android.data.sources.agro.AgroFeedItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject

/**
 * One thing that happened, whoever it happened to.
 *
 * The three kinds arrive from different places and are stored differently — the circle's events are
 * derived server-side and never cached, a drop is a row in Room — so they are wrapped here rather
 * than flattened into a common record. Nothing is lost, and each still renders as itself.
 */
@Immutable
internal sealed interface ActivityItem {
    /** When it happened, ISO-8601, for the one ordering the whole screen is sorted by. */
    val at: String

    /** Somebody in the circle crossed a threshold, put something on repeat, found a favourite. */
    @Immutable
    data class Milestone(val item: AgroFeedItem) : ActivityItem {
        override val at: String get() = item.at

        /**
         * Everything the event is, not just who and when. One play can cross a milestone, put a
         * track on repeat and make a new favourite all at once, and history imported at the hour
         * stamps many plays with the same second — so a person and a time name several events.
         */
        val key: String
            get() = listOf("m", item.username, item.kind, item.artist, item.title.orEmpty(), item.count, item.at)
                .joinToString("\u0000")
    }

    /** A friend handed you a song. */
    @Immutable
    data class Shared(val drop: AgroDrop) : ActivityItem {
        override val at: String get() = drop.createdAt
    }

    /**
     * Somebody the user follows put something out.
     *
     * It carries a day and no hour, so it sorts from the start of that day.
     */
    @Immutable
    data class Release(val release: ArtistRelease) : ActivityItem {
        override val at: String = release.releasedOn.atStartOfDay(ZoneOffset.UTC).toInstant().toString()
    }
}

/** Which slice of the feed is showing. */
internal enum class ActivityFilter(@param:StringRes val label: Int) {
    ALL(R.string.activity_filter_all),
    CIRCLE(R.string.activity_filter_circle),
    SHARED(R.string.activity_filter_shared),
    RELEASES(R.string.activity_filter_releases)
}

@Immutable
internal data class ActivityUiState(
    val items: List<ActivityItem> = emptyList(),
    val filter: ActivityFilter = ActivityFilter.ALL,
    val unread: Int = 0,
    val loading: Boolean = true,
    /**
     * True while new release checks are turned off in Settings. "Nobody you follow has released
     * anything" and "nobody is looking" are different facts, and only one is the user's to act on.
     */
    val releaseChecksOff: Boolean = false,
    /** A @StringRes saying why the circle's activity could not be read, or null. What was shown stays. */
    val error: Int? = null
) {
    /** [items] with [filter] applied. Computed here so the screen has nothing to decide. */
    val visible: List<ActivityItem>
        get() = when (filter) {
            ActivityFilter.ALL -> items
            ActivityFilter.CIRCLE -> items.filterIsInstance<ActivityItem.Milestone>()
            ActivityFilter.SHARED -> items.filterIsInstance<ActivityItem.Shared>()
            ActivityFilter.RELEASES -> items.filterIsInstance<ActivityItem.Release>()
        }
}

/**
 * Everything that has happened lately, in one list.
 *
 * The circle's activity and the songs friends have sent used to be two screens reached from two
 * tiles, which meant checking whether anything had happened was two journeys and a decision about
 * which one to make first. They are the same question. This answers it once, newest first,
 * whichever kind of thing the newest turns out to be.
 *
 * The circle's *recap* — the anthem, the leaderboards, the taste matrix — deliberately stays on its
 * own screen. It is not something that happened; it is a summary of a period, and folding a set of
 * charts into a chronological feed would put a bar chart between two events and call it news.
 */
@HiltViewModel
internal class ActivityViewModel @Inject constructor(
    private val feedApi: AgroFeedApi,
    private val drops: DropsRepository,
    private val releases: ArtistReleaseRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _state = MutableStateFlow(ActivityUiState())
    val state: StateFlow<ActivityUiState> = _state.asStateFlow()

    init {
        observeDrops()
        observeReleases()
        refresh()
    }

    fun setFilter(filter: ActivityFilter) {
        _state.update { it.copy(filter = filter) }
    }

    /**
     * Room first and continuously: drops are cached, so the shared half of this list is on screen
     * before any request goes out, and stays live as new ones land.
     */
    private fun observeDrops() {
        viewModelScope.launch {
            drops.inbox.collect { incoming ->
                _state.update { current ->
                    current.copy(
                        items = merge(current.milestones(), incoming, current.releases()),
                        unread = incoming.count { it.readAt == null }
                    )
                }
            }
        }
    }

    /** Read from Room, where the release check keeps them: the list and the notification always agree. */
    private fun observeReleases() {
        viewModelScope.launch {
            combine(
                releases.observeSince(LocalDate.now().minusDays(RECENT_WINDOW_DAYS)),
                secureStorage.isArtistReleaseNotificationEnabled
            ) { recent, checking -> recent.map(ActivityItem::Release) to !checking }
                .collect { (recent, off) ->
                    _state.update { current ->
                        current.copy(
                            items = merge(current.milestones(), current.shared(), recent),
                            releaseChecksOff = off
                        )
                    }
                }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            drops.refresh()
            val feedResult = feedApi.friendActivity()
            _state.update { current ->
                current.copy(
                    // A failed read has not found that nothing happened: the events already on
                    // screen stay, and the error says why they did not refresh.
                    items = merge(feedResult.getOrElse { current.milestones() }, current.shared(), current.releases()),
                    error = feedResult.exceptionOrNull()?.userMessageRes(),
                    loading = false
                )
            }
        }
    }

    private fun ActivityUiState.milestones(): List<AgroFeedItem> =
        items.filterIsInstance<ActivityItem.Milestone>().map { it.item }

    private fun ActivityUiState.shared(): List<AgroDrop> =
        items.filterIsInstance<ActivityItem.Shared>().map { it.drop }

    private fun ActivityUiState.releases(): List<ActivityItem.Release> =
        items.filterIsInstance<ActivityItem.Release>()

    /**
     * Newest first, by the timestamp each kind carries.
     *
     * Compared as strings, which is only correct because both ends emit ISO-8601 in UTC — the one
     * format that sorts lexicographically in the same order it sorts chronologically. Parsing every
     * item on every emission to get the same answer would be work for nothing.
     */
    private fun merge(
        feed: List<AgroFeedItem>,
        incoming: List<AgroDrop>,
        releases: List<ActivityItem.Release>
    ): List<ActivityItem> =
        // Distinct, because the same event reported twice would otherwise be two rows with one key.
        (
            feed.distinct().map(ActivityItem::Milestone) +
                incoming.map(ActivityItem::Shared) +
                releases
            )
            .sortedByDescending { it.at }

    private companion object {
        /**
         * How far back a release still counts as news.
         *
         * Long enough that coming back from a fortnight away still shows what was missed.
         */
        const val RECENT_WINDOW_DAYS = 30L
    }
}
