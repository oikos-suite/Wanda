package com.wander.android.core.work

import android.app.ActivityManager
import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wander.android.core.notification.FriendNotifier
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.repository.SocialCatchUp
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Brings in what friends sent while the app is closed. See [SocialCatchUp].
 *
 * Asks nothing when the answer could not be shown, or while the app is on screen and the sync
 * socket is already saying it. A server out of reach is not retried: the next pass is soon enough.
 */
@HiltWorker
internal class SocialCatchUpWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val catchUp: SocialCatchUp,
    private val notifier: FriendNotifier,
    private val secureStorage: SecureStorage
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (secureStorage.agroConfigured.value && notifier.canPost() && !isOnScreen()) catchUp.run()
        return Result.success()
    }

    private fun isOnScreen(): Boolean {
        val process = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(process)
        return process.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }
}

/** When [SocialCatchUpWorker] runs. */
@Singleton
class SocialCatchUpScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /**
     * Every half hour while there is a network and some battery left.
     *
     * Three small requests, batched by Android with whatever else is due, and spaced out by it on a
     * phone that sits idle. A push would be faster and needs a push service this app does not have.
     */
    fun schedule() {
        val request = PeriodicWorkRequestBuilder<SocialCatchUpWorker>(30, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK)
    }

    private companion object {
        const val PERIODIC_WORK = "social_catch_up"
    }
}
