package com.wander.android.data.repository

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.database.sqlite.SQLiteException
import androidx.room.Room
import com.wander.android.BuildConfig
import com.wander.android.core.crash.CrashFiles
import com.wander.android.core.crash.CrashText
import com.wander.android.core.crash.FrozenTrace
import com.wander.android.core.crash.ProcessExits
import com.wander.android.core.crash.Secrets
import com.wander.android.core.crash.leaksIn
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.dao.LibrarySizeDao
import com.wander.android.core.database.entity.HistoryEntity
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.i18n.AppLocaleStore
import com.wander.android.core.playback.BluetoothAudioOutput
import com.wander.android.core.playback.SpeedAndPitch
import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.report.BugReport
import com.wander.android.data.report.MusicFacts
import com.wander.android.data.report.PhoneFacts
import com.wander.android.data.report.plain
import com.wander.android.data.sources.IMusicSource
import com.wander.android.data.sources.SourceCapabilities
import com.wander.android.data.sources.StreamInfo
import com.wander.android.data.sources.navidrome.NavidromeStreamQuality
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowActivityManager.ApplicationExitInfoBuilder

/** The whole report, off a phone with a private life: accounts signed in, music played, a crash and a freeze. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-rFR-night")
class BugReportRepositoryTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val db = Room.inMemoryDatabaseBuilder(app, WanderDatabase::class.java).allowMainThreadQueries().build()
    private val crashes = CrashFiles(app)

    init {
        shadowOf(app.packageManager).setInstallSourceInfo(app.packageName, app.packageName, "dev.imranr.obtainium")
    }

    private val storage = SecureStorage(FakeSharedPreferences()).apply {
        setNavidromeCredentials("https://music.example.org", "karim", "hunter2")
        setYtMusicSession("SID=eyJhbGci")
        ytMusicAccountName = "Karim B"
        playbackPrefs.setNavidromeQualityMobile(NavidromeStreamQuality.KBPS_192)
    }

    @After
    fun close() = db.close()

    private fun reports(library: LibrarySizeDao = db.librarySizeDao()) = BugReportRepository(
        app,
        PhoneFacts(app, AppLocaleStore(app), storage),
        MusicFacts(
            setOf(
                ASource(SourceType.YTMUSIC, true),
                ASource(SourceType.NAVIDROME, true),
                ASource(SourceType.DEEZER, false)
            ),
            library,
            storage,
            BluetoothAudioOutput(app)
        ),
        ProcessExits(app),
        crashes
    )

    private fun build(): BugReport = runBlocking { reports().build().getOrThrow() }

    private fun crash(n: Int) {
        val error = IllegalStateException(Secrets[n], IOException(Secrets[n]))
        crashes.add(CrashText.of(error, false, "1.0.$n (1)", Instant.ofEpochSecond(n.toLong())), n.toLong())
    }

    @Test
    fun itSaysWhatHelpsAndNothingPrivate() {
        runBlocking {
            db.trackDao().insertNewTracks(listOf(track(SourceType.NAVIDROME, "1"), track(SourceType.NAVIDROME, "2")))
            db.trackDao().insertNewTracks(listOf(track(SourceType.YTMUSIC, "3")))
            db.historyDao().insertPlays(listOf(HistoryEntity(trackId = "navidrome:1")))
        }
        shadowOf(app.getSystemService(ActivityManager::class.java)).addApplicationExitInfo(
            ApplicationExitInfoBuilder.newBuilder()
                .setReason(ApplicationExitInfo.REASON_ANR)
                .setDescription(Secrets.first())
                .setTraceInputStream(FrozenTrace.byteInputStream())
                .build()
        )
        crash(1)
        crash(2)

        val report = build()
        val text = report.text
        val expected = listOf(
            "Wanda: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), debug, names not changed",
            "Installed by: dev.imranr.obtainium",
            "Android: 15 (API 35)",
            "Language: fr-FR, chosen in Wanda: none",
            "Text size: 1.0",
            "Dark mode: on, theme in Wanda: SYSTEM",
            "Connected: Subsonic, YouTube Music",
            "Library: 3 tracks (2 Subsonic, 1 YouTube Music), 0 albums, 0 playlists, 1 plays",
            "Audio offload for songs: on, Bluetooth output: off",
            "Subsonic quality: ORIGINAL on Wi-Fi, KBPS_192 on mobile data",
            "Deezer quality: AUTO",
            "Loudness: AUTO, 0 dB",
            "Main thread: Blocked",
            "Version: 1.0.2 (1)",
            "Caused by: java.io.IOException"
        )
        for (line in expected) assertTrue("$line in:\n$text", line in text.lines())
        assertTrue(text, text.indexOf("1.0.2 (1)") < text.indexOf("1.0.1 (1)"))
        assertTrue(report.hasCrashes)
        assertEquals("in:\n$text", emptyList<String>(), leaksIn(text))
        assertFalse(text, "hunter2" in text || "Karim" in text)
    }

    @Test
    fun aSpeedOtherThanNormalTurnsOffloadOffInTheReportToo() {
        storage.playbackPrefs.modes.setSpeedAndPitch(forEpisodes = false, SpeedAndPitch(speed = 1.5f))
        val lines = build().text.lines()
        assertTrue("Audio offload for songs: off, Bluetooth output: off" in lines)
        assertTrue("Speed: 1.5, pitch: 1.0" in lines)
    }

    /** A broken database is a likely reason to be here, so it must not take the report down with it. */
    @Test
    fun aDatabaseThatCannotBeReadIsSaid() {
        val broken = object : LibrarySizeDao by db.librarySizeDao() {
            override suspend fun albums(): Int = throw SQLiteException(Secrets[8])
        }
        val text = runBlocking { reports(broken).build().getOrThrow().text }
        assertTrue(text, "Library: could not be read (SQLiteException)" in text.lines())
        assertEquals(emptyList<String>(), leaksIn(text))
    }

    /** One test for both: `FileProvider` keeps the first folder it was asked about for the whole process. */
    @Test
    fun whatIsSharedIsWhatWasShownAndGoesWithTheCrashes() {
        crash(1)
        val report = build()
        val uri = runBlocking { reports().shareableFile(report).getOrThrow() }
        val shared = app.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
        assertEquals(report.text, shared)
        for (section in report.sections) assertTrue("${section.title}\n${section.body}\n" in shared)

        runBlocking { reports().deleteCrashes().getOrThrow() }
        assertFalse(build().hasCrashes)
        assertTrue(runCatching { app.contentResolver.openInputStream(uri) }.isFailure)
    }

    @Test
    fun aPhonesOwnWordsAreHeldToPlainOnes() {
        assertEquals("Pixel 8 Pro", plain("Pixel 8 Pro"))
        assertEquals("httpskb.exampleu1", plain("https://kb.example?u=1\n"))
        assertEquals(60, plain("a".repeat(500)).length)
    }

    private fun track(source: SourceType, id: String) = TrackEntity(
        id = source.idPrefix + id, sourceTrackId = id, source = source, title = "L’Aigle noir", artist = "Barbara",
        album = null, albumId = null, artistId = null, durationMs = 1, artworkUrl = null, streamUri = null,
        trackNumber = null, discNumber = null, year = null, genre = null, bitRateKbps = null, format = null
    )

    private class ASource(override val sourceType: SourceType, connected: Boolean) : IMusicSource {
        override val displayName = "Karim’s server"
        override val capabilities = SourceCapabilities()
        override val isConfigured: StateFlow<Boolean> = MutableStateFlow(connected)
        override suspend fun search(query: String): Result<List<UnifiedTrack>> = Result.success(emptyList())
        override suspend fun getStreamInfo(trackId: String): Result<StreamInfo> =
            Result.failure(UnsupportedOperationException())
    }
}
