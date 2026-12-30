package com.wander.android.data.report

import android.database.sqlite.SQLiteException
import com.wander.android.core.database.dao.LibrarySizeDao
import com.wander.android.core.playback.BluetoothAudioOutput
import com.wander.android.core.playback.offloadAllowed
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.sources.IMusicSource
import com.wander.android.data.sources.deezer.DeezerAudioFormat
import javax.inject.Inject

/**
 * The kinds of source connected, how much they hold and how playback is set, for a [BugReport]:
 * never which server, which account, or a title.
 */
internal class MusicFacts @Inject constructor(
    private val sources: Set<@JvmSuppressWildcards IMusicSource>,
    private val library: LibrarySizeDao,
    private val storage: SecureStorage,
    private val bluetooth: BluetoothAudioOutput
) {
    suspend fun lines(): List<String> {
        val connected = sources.filter { it.isConfigured.value }.sortedBy { it.sourceType.priority }
        return listOf(
            "Connected: ${connected.joinToString { it.sourceType.displayName }.ifEmpty { "nothing" }}",
            "Library: ${librarySize()}"
        ) + playback()
    }

    /** A database that cannot be read is worth reporting, so it is said rather than left to fail the report. */
    private suspend fun librarySize(): String = try {
        val tracks = library.tracksBySource()
        val bySource = tracks.joinToString { "${it.tracks} ${it.source.displayName}" }
        "${tracks.sumOf { it.tracks }} tracks" + (if (bySource.isEmpty()) "" else " ($bySource)") +
            ", ${library.albums()} albums, ${library.playlists()} playlists, ${library.plays()} plays"
    } catch (e: SQLiteException) {
        "could not be read (${e.javaClass.simpleName})"
    }

    private fun playback(): List<String> {
        val prefs = storage.playbackPrefs
        val speed = prefs.modes.speedAndPitch(forEpisodes = false)
        val onBluetooth = bluetooth.connected.value
        val offload = offloadAllowed(isLive = false, speed, skipsSilence = false, onBluetooth)
        return listOf(
            "Audio offload for songs: ${onOff(offload)}, Bluetooth output: ${onOff(onBluetooth)}",
            "Speed: ${speed.speed}, pitch: ${speed.pitch}",
            "Subsonic quality: ${prefs.navidromeQualityWifi.value} on Wi-Fi, " +
                "${prefs.navidromeQualityMobile.value} on mobile data",
            "Deezer quality: ${DeezerAudioFormat.fromTag(storage.deezerAudioQuality)?.tag ?: "AUTO"}",
            "Loudness: ${storage.loudness.mode.value}, ${storage.loudness.preampDb.value} dB",
            "Ready the next track: ${onOff(prefs.isPreloadNextEnabled.value)}, " +
                "skip silence: ${onOff(prefs.isSkipSilenceEnabled.value)}, " +
                "offline mode: ${onOff(prefs.isOfflineMode.value)}"
        )
    }
}
