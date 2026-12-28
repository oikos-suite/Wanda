package com.wander.android.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wander.android.core.notification.ArtistReleaseNotifier
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.repository.releases.ArtistReleaseRepository
import com.wander.android.data.sources.agro.AgroAuthError
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Finds out what the artists the user follows have released, and says so.
 *
 * A poll rather than a push: nothing tells a phone that a record came out short of a push service,
 * a dependency this app does not otherwise carry. So the phone asks.
 *
 * What was found and what was said are two steps, each remembered in Room. A release found while
 * notifications were blocked, or by a run that was stopped before it could post, is still waiting
 * for the next one, and one already announced is never announced again.
 *
 * Re-checks the setting rather than trusting the work to have been cancelled. An enqueued periodic
 * request survives the toggle until the cancellation lands, and a notification arriving after the
 * user turned it off is the thing that loses their trust.
 */
@HiltWorker
internal class ArtistReleaseWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val releases: ArtistReleaseRepository,
    private val notifier: ArtistReleaseNotifier,
    private val secureStorage: SecureStorage
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Follows live on the paired server; without one there is nobody to ask about.
        if (!secureStorage.isArtistReleaseNotificationEnabled.value || !secureStorage.agroConfigured.value) {
            return Result.success()
        }
        val checked = releases.check()
        // Whatever the check got through is worth saying, even when it could not finish.
        val news = releases.unannounced()
        if (notifier.notifyReleases(news)) releases.markAnnounced(news)
        return checked.fold(onSuccess = { Result.success() }, onFailure = ::retryOrGiveUp)
    }

    /**
     * Tries again soon, a few times: what already went through is not asked for twice. A rejected
     * credential will not fix itself. Giving up ends only this run, the next is hours away.
     */
    private fun retryOrGiveUp(error: Throwable): Result =
        if (error is AgroAuthError || runAttemptCount >= MAX_RETRIES) Result.failure() else Result.retry()

    private companion object {
        const val MAX_RETRIES = 3
    }
}

/** When [ArtistReleaseWorker] runs. */
@Singleton
class ArtistReleaseScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /**
     * Every six hours, on any connection.
     *
     * Often enough that a release is same-day news. A check is a few kilobytes per artist, so it no
     * longer waits for Wi-Fi: somebody who lives on mobile data was never told anything.
     */
    fun enable() {
        val request = PeriodicWorkRequestBuilder<ArtistReleaseWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()

        // UPDATE rather than KEEP, which would leave an install from before today waiting for Wi-Fi
        // forever. The clock is not reset, so opening the app is still not a way to poll.
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /** One check as soon as there is a network, for when the setting is turned on. */
    fun checkSoon() {
        val request = OneTimeWorkRequestBuilder<ArtistReleaseWorker>()
            .setConstraints(constraints())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(FIRST_CHECK, ExistingWorkPolicy.KEEP, request)
    }

    fun disable() {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK)
        WorkManager.getInstance(context).cancelUniqueWork(FIRST_CHECK)
    }

    private fun constraints() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

    private companion object {
        const val PERIODIC_WORK = "artist_release_check"
        const val FIRST_CHECK = "artist_release_first_check"
    }
}
