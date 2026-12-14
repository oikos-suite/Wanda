package com.wander.android.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.audio.fingerprint.AnalysisBlocker
import com.wander.android.core.audio.fingerprint.AnalysisConditions
import com.wander.android.core.audio.fingerprint.AnalysisFailure
import com.wander.android.core.audio.fingerprint.EmbeddingModelManager
import com.wander.android.core.audio.fingerprint.FingerprintIndexing
import com.wander.android.core.audio.fingerprint.FingerprintPace
import com.wander.android.core.audio.fingerprint.FingerprintProgress
import com.wander.android.core.database.dao.TrackDao
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.notification.WorkEta
import com.wander.android.core.notification.WorkProgressNotification
import com.wander.android.core.security.SecureStorage
import com.wander.android.core.work.WorkControls
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.FingerprintStatus
import com.wander.android.data.repository.FingerprintStatusRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@androidx.compose.runtime.Immutable
internal data class FingerprintsUiState(
    val sections: List<FingerprintSection> = emptyList(),
    val indexed: Int = 0,
    val total: Int = 0,
    val isLoading: Boolean = true,
    val isPaused: Boolean = false,
    val recognitionModel: EmbeddingModelManager.State = EmbeddingModelManager.State.Absent,
    /** Tracks with a neural fingerprint. The same number as [indexed] since the embedder
     *  became the only engine; kept as its own field because the screen names it separately. */
    val embedded: Int = 0,
    /** Songs not measured whose last try failed, by reason. They are retried on a backoff. */
    val failures: Map<AnalysisFailure, Int> = emptyMap(),
    /** What is happening now, always one of them: the line under the count. */
    val activity: FingerprintActivity = FingerprintActivity.STARTING,
    /** How many songs are being measured at once: more than one on the charger. */
    val lanes: Int = 0,
    /** How long the sweep has left, while it runs and once its pace is known. */
    val left: WorkEta.Estimate? = null
) {
    /** The one being decoded right now, if any — the line the screen leads with. */
    val processing: FingerprintRow?
        get() = sections.firstNotNullOfOrNull { section ->
            section.rows.firstOrNull { it.status == FingerprintStatus.PROCESSING }
        }

    val failed: Int get() = failures.values.sum()
}

/** What "when to measure" can change from this page, and the model check it also holds. */
internal class MeasureRules(
    val onMobileData: Boolean,
    val onMobileDataChange: (Boolean) -> Unit,
    /** Null until the model is downloaded: before that, the model's own card offers the download. */
    val onRecheckModel: (() -> Unit)?
)

/**
 * What the indexer has and has not done, for someone asking why a hum did not find their song.
 *
 * Sorted with the unmeasured first. A list of everything sorted by title would bury the answer:
 * the reason to open this screen is to find out what is *missing*, and on a mostly-indexed library
 * that is a handful of rows somewhere in the middle of thousands.
 */
@HiltViewModel
internal class FingerprintsViewModel @Inject constructor(
    trackDao: TrackDao,
    statuses: FingerprintStatusRepository,
    private val workControls: WorkControls,
    private val progress: FingerprintProgress,
    pace: FingerprintPace,
    private val embeddingModel: EmbeddingModelManager,
    private val secureStorage: SecureStorage,
    @ApplicationContext private val context: Context
) : ViewModel() {

    /** Whether measuring may use mobile data, the one rule of "when to measure" a person can change. */
    val measuresOnMobileData: StateFlow<Boolean> = secureStorage.isIndexOnMobileDataEnabled

    /** The same switch as the settings page's, with the same effect: rescheduled, and started now if allowed. */
    fun setMeasuresOnMobileData(enabled: Boolean) {
        secureStorage.setIndexOnMobileDataEnabled(enabled)
        FingerprintIndexing.schedulePeriodic(context, allowMobileData = enabled)
        if (enabled) {
            progress.retryFailures()
            FingerprintIndexing.enqueueNow(context)
        }
    }

    /** Fetches the ~34 MB recognition model, or retries a failed download. */
    fun downloadRecognitionModel() {
        viewModelScope.launch { embeddingModel.download() }
    }

    /** Re-runs the load + one-inference check on the model already on disk. */
    fun verifyRecognitionModel() {
        viewModelScope.launch { embeddingModel.verifyNow() }
    }

    /** Tries every failed song again, now, whatever the network and the battery. */
    fun retryFailures() {
        progress.retryFailures()
        FingerprintIndexing.enqueueNow(context)
    }

    init {
        // Opening this screen makes sure a run is queued: `KEEP` joins one already there, so this
        // never restarts a run, it only brings back a sweep that ended on an error.
        if (!workControls.isPaused(WorkProgressNotification.Kind.FINGERPRINT).value) {
            FingerprintIndexing.enqueue(context, allowMobileData = secureStorage.isIndexOnMobileDataEnabled.value)
        }
    }

    /** Pauses measuring, or lifts the pause and starts it again. */
    fun setPaused(paused: Boolean) {
        if (paused) {
            workControls.pause(WorkProgressNotification.Kind.FINGERPRINT)
        } else {
            // An explicit resume is also the user saying "try the ones that failed again" — it is
            // the only gesture that means that, and without it a track the indexer could not reach
            // stays skipped for the life of the process.
            progress.retryFailures()
            workControls.resume(WorkProgressNotification.Kind.FINGERPRINT)
        }
    }

    /**
     * The whole library, re-sorted whenever a measurement lands.
     *
     * This screen genuinely needs every row — it groups and counts them — so it is the one place
     * that legitimately loads the lot. What it must not do is *re-map* the lot on every tick, and
     * that is what it was doing: `statuses()` carries a one-second ticker so that a failed
     * measurement eventually turns red, and combining it directly meant a thousand
     * entity-to-model conversions and a thousand-row sort every second, for a screen showing
     * thirty rows.
     *
     * The tracks are therefore mapped only when *the tracks* change, and the statuses are folded in
     * afterwards — the sort is over rows that already exist, and the ticker no longer touches the
     * conversion at all.
     */
    private val libraryRows: Flow<List<LibraryTrack>> = trackDao.getFingerprintableTracksFlow()
        .map { entities -> entities.map { LibraryTrack(it.toUnifiedTrack(), it.failureOrNull()) } }
        .flowOn(Dispatchers.Default)

    /** What would hold a queued run back, read again every few seconds while the screen is open. */
    private val blocker: Flow<AnalysisBlocker?> = flow {
        while (true) {
            emit(AnalysisConditions.blocker(context, secureStorage.isIndexOnMobileDataEnabled.value))
            delay(CONDITIONS_TICK_MS)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    private val measured: Flow<List<FingerprintRow>> = combine(
        libraryRows,
        // Conflated: during an indexing pass the statuses change faster than a person can read
        // them, and every intermediate state costs a full sort. The screen wants the latest answer,
        // not each of them.
        statuses.statuses().conflate()
    ) { tracks, byId ->
        tracks
            .map { (track, failure) ->
                val status = byId[track.id] ?: FingerprintStatus.MISSING
                FingerprintRow(track, status, failure.takeIf { status == FingerprintStatus.MISSING })
            }
            // Processing first, then missing, then done — most actionable at the top.
            .sortedWith(
                compareBy<FingerprintRow> {
                    when (it.status) {
                        FingerprintStatus.PROCESSING -> 0
                        FingerprintStatus.MISSING -> 1
                        FingerprintStatus.INDEXED -> 2
                    }
                }.thenBy { it.track.title.lowercase() }
            )
    }

    val state: StateFlow<FingerprintsUiState> = combine(
        measured,
        workControls.isPaused(WorkProgressNotification.Kind.FINGERPRINT),
        embeddingModel.state,
        // Paired, because `combine` takes five flows: what runs now, and how long it has left.
        combine(progress.indexing, pace.left, ::Pair),
        blocker
    ) { rows, paused, model, (indexing, left), blocker ->
        val indexed = rows.count { it.status == FingerprintStatus.INDEXED }
        val failures = failuresOf(rows)
        val failed = failures.values.sum()
        FingerprintsUiState(
            sections = sectionsOf(rows),
            indexed = indexed,
            total = rows.size,
            isLoading = false,
            isPaused = paused,
            recognitionModel = model,
            // Counted from the rows on screen, not from the whole table: the two used to have
            // different denominators (a global embedding count over a library-only row count),
            // which is how "200 of 200" appeared next to a list where nothing was green.
            embedded = indexed,
            failures = failures,
            activity = FingerprintActivity.of(
                paused = paused,
                modelReady = model == EmbeddingModelManager.State.Ready,
                measuring = indexing.isNotEmpty(),
                remaining = rows.size - indexed - failed,
                failed = failed,
                blocker = blocker
            ),
            lanes = indexing.size,
            left = left
        )
    }
        // The grouping and the thousand-row sort are real work and have no business on the main
        // thread; `combine` runs its transform on the collector's dispatcher by default.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FingerprintsUiState())

    private companion object {
        /** Often enough that "waiting for Wi-Fi" goes away soon after Wi-Fi comes back. */
        const val CONDITIONS_TICK_MS = 5_000L
    }
}

/** A library track, and why its last measurement failed if it did. */
private data class LibraryTrack(val track: UnifiedTrack, val failure: AnalysisFailure?)

private fun TrackEntity.failureOrNull(): AnalysisFailure? =
    if (attempts > 0) AnalysisFailure.fromStored(lastFailure) else null
