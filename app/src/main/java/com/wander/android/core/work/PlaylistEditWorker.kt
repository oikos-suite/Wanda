package com.wander.android.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.wander.android.data.repository.PlaylistEditOutbox
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Sends the playlist edits their backends have not taken yet; see [PlaylistEditOutbox]. */
@HiltWorker
internal class PlaylistEditWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val outbox: PlaylistEditOutbox
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = if (outbox.drain()) Result.retry() else Result.success()
}
