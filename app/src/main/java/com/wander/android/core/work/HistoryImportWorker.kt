package com.wander.android.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.wander.android.R
import com.wander.android.core.network.UserFacingException
import com.wander.android.core.network.userReason
import com.wander.android.core.notification.WorkProgressNotification
import com.wander.android.core.security.SecureStorage
import com.wander.android.core.text.UiText
import com.wander.android.core.text.uiText
import com.wander.android.data.history.HistoryImportSource
import com.wander.android.data.history.HistoryImportWriter
import com.wander.android.data.history.HistoryPageParsers
import com.wander.android.data.history.ImportedPage
import com.wander.android.data.history.ListenBrainzHistoryApi
import com.wander.android.data.sources.scrobble.LastFmClient
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Imports one account's whole listening history from Last.fm or ListenBrainz, newest first.
 *
 * Room is the checkpoint: each page is written as soon as it is read, and every listen carries its
 * service's identity, so a run that is stopped or fails part-way can simply be started again and
 * skips what it already wrote.
 */
@HiltWorker
internal class HistoryImportWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val writer: HistoryImportWriter,
    private val lastFm: LastFmClient,
    private val listenBrainz: ListenBrainzHistoryApi,
    private val secureStorage: SecureStorage,
    private val notifications: WorkProgressNotification
) : CoroutineWorker(context, params) {

    private var read = 0
    private var added = 0
    private var alreadyThere = 0

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val source = inputData.getString(KEY_SOURCE)?.let(HistoryImportSource::valueOf)
            ?: return@withContext Result.failure()
        val user = inputData.getString(KEY_USER)?.trim().orEmpty()
        val keepOverlap = inputData.getBoolean(KEY_KEEP_OVERLAP, false)
        if (user.isEmpty()) return@withContext failed(uiText(R.string.reason_no_account_name))
        if (source == HistoryImportSource.LASTFM && !lastFm.hasAppKey) {
            return@withContext failed(uiText(R.string.reason_lastfm_no_key))
        }

        report()
        var cursor: Long? = if (source == HistoryImportSource.LASTFM) 1L else null
        do {
            val page = fetch(source, user, cursor).getOrElse { return@withContext failed(it.userReason()) }
            val counts = writer.write(page.listens, keepOverlap)
            read += page.listens.size
            added += counts.added
            alreadyThere += counts.alreadyThere
            report()
            // ListenBrainz pages step back by time; a page that does not reach further back than
            // the one before it would ask for itself forever.
            val next = page.next
            val stuck = source == HistoryImportSource.LISTENBRAINZ && next != null && cursor != null && next >= cursor
            cursor = next.takeUnless { stuck }
            if (cursor != null) delay(PAGE_SPACING_MS)
        } while (cursor != null)

        Result.success(counts())
    }

    /** One page, tried a few times: one dropped connection should not end an import of years. */
    private suspend fun fetch(source: HistoryImportSource, user: String, cursor: Long?): kotlin.Result<ImportedPage> {
        var page = fetchOnce(source, user, cursor)
        var attempt = 0
        // A refusal that names the problem (no such user, a bad key) will not change on retry.
        while (page.isFailure && page.exceptionOrNull() !is UserFacingException && ++attempt < ATTEMPTS) {
            delay(RETRY_BASE_MS shl attempt)
            page = fetchOnce(source, user, cursor)
        }
        return page
    }

    private suspend fun fetchOnce(
        source: HistoryImportSource,
        user: String,
        cursor: Long?
    ): kotlin.Result<ImportedPage> =
        when (source) {
            HistoryImportSource.LASTFM -> {
                val number = checkNotNull(cursor).toInt()
                lastFm.recentTracks(user, number).map { HistoryPageParsers.lastFm(it, number) }
            }
            HistoryImportSource.LISTENBRAINZ ->
                listenBrainz.listens(user, cursor, secureStorage.scrobbling.listenBrainzToken)
                    .map { HistoryPageParsers.listenBrainz(it, ListenBrainzHistoryApi.PAGE) }
        }

    private fun counts() = workDataOf(KEY_READ to read, KEY_ADDED to added, KEY_ALREADY to alreadyThere)

    private fun failed(reason: UiText) = Result.failure(
        workDataOf(
            KEY_READ to read,
            KEY_ADDED to added,
            KEY_ALREADY to alreadyThere,
            KEY_ERROR to reason.resolve(applicationContext)
        )
    )

    private suspend fun report() {
        setProgress(counts())
        try {
            setForeground(
                notifications.foregroundInfo(
                    kind = WorkProgressNotification.Kind.HISTORY_IMPORT,
                    title = applicationContext.getString(R.string.history_import_notif_title),
                    text = applicationContext.getString(R.string.history_import_notif_text, read, added)
                )
            )
        } catch (_: IllegalStateException) {
            // Android 12+ can refuse a foreground start from the background; the import goes on.
        }
    }

    companion object {
        const val KEY_SOURCE = "source"
        const val KEY_USER = "user"
        const val KEY_KEEP_OVERLAP = "keep_overlap"
        const val KEY_READ = "read"
        const val KEY_ADDED = "added"
        const val KEY_ALREADY = "already"
        const val KEY_ERROR = "error"

        /** Last.fm asks for no more than five requests a second; this stays well under. */
        private const val PAGE_SPACING_MS = 300L
        private const val ATTEMPTS = 3
        private const val RETRY_BASE_MS = 2_000L
    }
}
