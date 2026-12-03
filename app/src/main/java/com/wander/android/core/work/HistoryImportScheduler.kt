package com.wander.android.core.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.wander.android.core.notification.WorkProgressNotification
import com.wander.android.data.history.HistoryImportSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Where an import is, for the sheet that started it. */
data class HistoryImportState(
    val phase: Phase = Phase.IDLE,
    val read: Int = 0,
    val added: Int = 0,
    val alreadyThere: Int = 0,
    /** Why it stopped, when [phase] is [Phase.FAILED]. */
    val error: String? = null
) {
    enum class Phase { IDLE, RUNNING, DONE, FAILED }
}

/** Starts and follows the one history import that can run at a time. */
@Singleton
internal class HistoryImportScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /** Starts an import; one already running is left to finish rather than restarted. */
    fun start(source: HistoryImportSource, user: String, keepOverlap: Boolean) {
        val request = OneTimeWorkRequestBuilder<HistoryImportWorker>()
            .setInputData(
                workDataOf(
                    HistoryImportWorker.KEY_SOURCE to source.name,
                    HistoryImportWorker.KEY_USER to user,
                    HistoryImportWorker.KEY_KEEP_OVERLAP to keepOverlap
                )
            )
            .addTag(WorkControls.tagFor(WorkProgressNotification.Kind.HISTORY_IMPORT))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }

    /** The latest run: running, or how the last one ended. */
    fun observe(): Flow<HistoryImportState> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(WORK_NAME).map { infos ->
            val info = infos.lastOrNull() ?: return@map HistoryImportState()
            val data = if (info.state.isFinished) info.outputData else info.progress
            HistoryImportState(
                phase = when (info.state) {
                    WorkInfo.State.SUCCEEDED -> HistoryImportState.Phase.DONE
                    WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> HistoryImportState.Phase.FAILED
                    else -> HistoryImportState.Phase.RUNNING
                },
                read = data.getInt(HistoryImportWorker.KEY_READ, 0),
                added = data.getInt(HistoryImportWorker.KEY_ADDED, 0),
                alreadyThere = data.getInt(HistoryImportWorker.KEY_ALREADY, 0),
                error = data.getString(HistoryImportWorker.KEY_ERROR)?.ifEmpty { null }
            )
        }

    private companion object {
        const val WORK_NAME = "wanda_history_import"
    }
}
