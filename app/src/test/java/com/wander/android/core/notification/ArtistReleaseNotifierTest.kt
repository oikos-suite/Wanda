package com.wander.android.core.notification

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.foldDatabase
import com.wander.android.data.model.ArtistRelease
import com.wander.android.data.model.ReleaseKind
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "en")
class ArtistReleaseNotifierTest {
    private lateinit var db: WanderDatabase
    private lateinit var notifier: ArtistReleaseNotifier
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun open() {
        db = foldDatabase()
        notifier = ArtistReleaseNotifier(context, NotificationAvatars(context, db.friendDao()))
    }

    @After
    fun close() = db.close()

    @Test
    fun aFewReleasesEachSpeakForThemselves() = runTest {
        assertTrue(notifier.notifyReleases(releases(2)))
        assertEquals(setOf("Artist 1", "Artist 2"), titles())
    }

    @Test
    fun manyReleasesAreOneList() = runTest {
        assertTrue(notifier.notifyReleases(releases(5)))
        assertEquals(setOf("5 new releases"), titles())
        val lines = manager.activeNotifications.single().notification.extras
            .getCharSequenceArray(Notification.EXTRA_TEXT_LINES).orEmpty()
        assertEquals(5, lines.size)
    }

    @Test
    fun blockedNotificationsAreReportedAsNotPosted() = runTest {
        shadowOf(manager).setNotificationsEnabled(false)
        assertFalse(notifier.notifyReleases(releases(1)))
        assertEquals(emptySet<String>(), titles())
    }

    @Test
    fun theNightRunsAcrossMidnight() {
        assertTrue(ArtistReleaseNotifier.isNight(LocalTime.of(22, 0)))
        assertTrue(ArtistReleaseNotifier.isNight(LocalTime.of(0, 5)))
        assertTrue(ArtistReleaseNotifier.isNight(LocalTime.of(7, 59)))
        assertFalse(ArtistReleaseNotifier.isNight(LocalTime.of(8, 0)))
        assertFalse(ArtistReleaseNotifier.isNight(LocalTime.of(21, 59)))
    }

    private fun titles() = manager.activeNotifications
        .mapTo(HashSet()) { it.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString() }

    private fun releases(count: Int) = (1..count).map {
        ArtistRelease(
            id = "deezer:$it",
            artistId = "a$it",
            artist = "Artist $it",
            artistSourceId = null,
            title = "Title $it",
            kind = ReleaseKind.ALBUM,
            releasedOn = LocalDate.of(2026, 12, 28),
            artworkUrl = null
        )
    }
}
