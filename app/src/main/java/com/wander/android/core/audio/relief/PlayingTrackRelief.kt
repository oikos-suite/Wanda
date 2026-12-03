package com.wander.android.core.audio.relief

import android.content.Context
import android.os.BatteryManager
import com.wander.android.core.audio.fingerprint.FingerprintIndexing
import com.wander.android.core.audio.fingerprint.FingerprintTrackProcessor
import com.wander.android.core.database.dao.TrackDao
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.network.ConnectivityObserver
import com.wander.android.core.security.SecureStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Measures the shape of the track in the player while it plays, for the relief.
 *
 * The background request ([FingerprintIndexing.enqueueFor]) left most playing tracks without one:
 * it only looks at tracks in the library or already played, skips any the indexer is backing off
 * from after an earlier failure, and waits for Wi-Fi. So the relief this is for stayed the plain bar.
 * Here the track is decoded once it has played a little while, for its shape alone, whenever that
 * is cheap: its file is on the phone, or the network is not metered (or measuring on mobile data is
 * allowed), and the battery is not low. Otherwise it goes to that background request, which waits for those on its own.
 *
 * One track at a time, and only the latest asked for: tracks skipped past while one is being decoded
 * are not queued up behind it. Each track is decoded here once per run of the app; a failure is
 * recorded by the indexer like any other, and its sweep tries again on its own schedule.
 */
@Singleton
class PlayingTrackRelief @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val trackDao: TrackDao,
    private val processor: FingerprintTrackProcessor,
    private val connectivity: ConnectivityObserver,
    private val secureStorage: SecureStorage
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val wanted = MutableStateFlow<String?>(null)
    private val tried = ConcurrentHashMap.newKeySet<String>()

    init {
        // A StateFlow hands a slow collector only its latest value, which is the "latest asked
        // for" above: whatever was asked while a decode ran is replaced, not lined up. The wait
        // first leaves alone a track only skipped through, and the first seconds of a new song,
        // when the screen is busiest, to the screen: `collectLatest` drops the wait when the
        // track changes during it.
        scope.launch {
            wanted.filterNotNull().collectLatest { trackId ->
                if (trackId !in tried) {
                    delay(SETTLE_MS)
                    // Once started, a decode runs to the end and is stored, even if the track changed.
                    withContext(NonCancellable) { measure(trackId) }
                }
            }
        }
    }

    /** Asks for [trackId]'s shape, the track now playing, which has none yet. */
    fun request(trackId: String) {
        wanted.value = trackId
    }

    private suspend fun measure(trackId: String) {
        // A track with no row has nothing to decode it from; a live stream or an episode has no relief.
        val track = trackDao.getTrackById(trackId)?.takeUnless { it.isLive || it.isEpisode } ?: return
        val mobileData = secureStorage.isIndexOnMobileDataEnabled.value
        val cheap = (track.isOnDevice() || !connectivity.isMetered || mobileData) && !batteryLow()
        if (cheap) {
            tried += trackId
            processor.processTrack(track, needsFeatures = false, needsEmbedding = false, needsRelief = true)
        } else {
            FingerprintIndexing.enqueueFor(context, trackId, allowMobileData = mobileData)
        }
    }

    private fun TrackEntity.isOnDevice(): Boolean = !localFilePath.isNullOrBlank() || isDownloaded

    /** What `setRequiresBatteryNotLow` means to the framework, near enough; never while charging. */
    private fun batteryLow(): Boolean {
        val battery = context.getSystemService(BatteryManager::class.java) ?: return false
        val level = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return !battery.isCharging && level in 0..LOW_BATTERY_PERCENT
    }

    private companion object {
        const val LOW_BATTERY_PERCENT = 20

        /** How long a track plays before its shape is measured. */
        const val SETTLE_MS = 15_000L
    }
}
