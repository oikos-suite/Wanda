package com.wander.android.data.repository

import com.wander.android.core.database.dao.TrackDao
import com.wander.android.core.database.dao.TrackFoldDao
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.database.entity.TrackFoldEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext

/**
 * Keeps the Library at one row per song.
 *
 * The same song held from several sources, or as a lyric video beside the album track, used to be
 * one row each in Tracks, Liked and Offline: the matcher that folds them in search and radio was
 * never applied to the Library's own lists, which SQLite pages. So the folds are worked out here,
 * in Kotlin where the matcher lives, and written to `track_folds` for those queries to leave out.
 *
 * Nothing is deleted. A copy folded away is still in `tracks`, still plays, still syncs, and comes
 * back the moment the user keeps it apart from the others ("Séparer" in the merge preview).
 */
@Singleton
class LibraryFold @Inject constructor(
    private val foldDao: TrackFoldDao,
    private val trackDao: TrackDao,
    private val recordingRules: RecordingRulesRepository
) {

    /**
     * Re-folds whenever a song joins or leaves the collection, a like or a download moves, or the
     * pins and links change. Debounced, so a sync writing hundreds of rows folds once at the end.
     */
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        foldDao.observeStamp()
            .distinctUntilChanged()
            .debounce(SETTLE_MS)
            .onEach { refresh() }
            .launchIn(scope)
    }

    /** Works the folds out again and writes them if they changed. Returns how many rows fold away. */
    suspend fun refresh(): Int = withContext(Dispatchers.Default) {
        val rows = withContext(Dispatchers.IO) { foldDao.candidates() }
        val library = rows.filter(TrackEntity::isLibrary).mapTo(HashSet(), TrackEntity::id)
        val groups = RecordingFold.groups(
            rows.map(TrackEntity::toUnifiedTrack),
            recordingRules.current()
        ) { it.id in library }
        val folds = RecordingFold.folds(groups)

        withContext(Dispatchers.IO) {
            val stored = foldDao.getAllOnce().associate { it.trackId to it.keeperId }
            if (stored != folds) {
                foldDao.replaceAll(folds.map { (track, keeper) -> TrackFoldEntity(track, keeper) })
            }
            // One heart for one song: a like on any copy shows on the row that stands for them all.
            // Local only, the way likes already spread across renditions; unliking that row clears
            // the copies too (see [foldMatesOf]).
            groups.filter { group -> group.size > 1 && !group.first().isLiked && group.any { it.isLiked } }
                .forEach { group -> trackDao.setLiked(group.first().id, true) }
        }
        folds.size
    }

    /** The other rows shown as one song with [trackId]. */
    suspend fun foldMatesOf(trackId: String): List<String> =
        withContext(Dispatchers.IO) { foldDao.foldMatesOf(trackId).filter { it != trackId } }

    private companion object {
        const val SETTLE_MS = 2_000L
    }
}
