package com.wander.android.core.audio.fingerprint

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat

/** What keeps a queued analysis run from starting right now. */
enum class AnalysisBlocker {
    /**
     * No Wi-Fi, or no network at all when mobile data is allowed. Only the tracks that have to be
     * fetched wait on it: local files and downloads are measured on any network or none.
     */
    NETWORK,

    /** The battery is low; WorkManager holds the run until it is not. */
    BATTERY
}

/**
 * The rules [FingerprintIndexing] hands WorkManager, read back from the phone's current state, so
 * the Fingerprints screen can say why nothing is moving instead of showing a still bar.
 */
internal object AnalysisConditions {

    /** What stops a run from starting now, or null when nothing does. */
    fun blocker(context: Context, allowMobileData: Boolean): AnalysisBlocker? = when {
        !networkAllowed(context, allowMobileData) -> AnalysisBlocker.NETWORK
        batteryLow(context) -> AnalysisBlocker.BATTERY
        else -> null
    }

    /** Whether the network the user allows for measuring (Wi-Fi, or any with mobile data) is up. */
    fun networkAllowed(context: Context, allowMobileData: Boolean): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = manager?.activeNetwork?.let(manager::getNetworkCapabilities) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (allowMobileData || capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED))
    }

    /** The system's own "battery low", which is what `setRequiresBatteryNotLow` waits on. */
    private fun batteryLow(context: Context): Boolean {
        val status = ContextCompat.registerReceiver(
            context,
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return when {
            status == null -> false
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
                status.getBooleanExtra(BatteryManager.EXTRA_BATTERY_LOW, false)
            else -> level >= 0 && scale > 0 && level * PERCENT / scale <= LOW_PERCENT
        }
    }

    private const val PERCENT = 100

    /** The platform's default low-battery level, for the releases before it said so itself. */
    private const val LOW_PERCENT = 15
}
