package com.wander.android.ui.screens.settings

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import com.wander.android.MainActivity
import com.wander.android.R
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.dialogTextBounds
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.components.windowTextBounds
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The bug report's page: all of it can be read before it is shared, and the two actions act. With
 * `FEATURE_SHOTS`, also films it in both languages and themes, top then crash, into
 * `app/build/feature-shots/`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "en-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BugReportPageTest {
    @get:Rule
    val folder = TemporaryFolder()

    @After
    fun forgetCovers() = forgetShotCovers()

    private var shares = 0
    private var deletes = 0
    private lateinit var activity: Activity

    private fun film(
        state: BugReportUiState = BugReportUiState(SampleReport),
        dark: Boolean = false,
        into: File = File(folder.root, "frames")
    ): GestureFilm {
        val built = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity = built
        val clock = setFilmedContent(built) {
            BugReportShotPage(dark, state, onShare = { shares++ }, onDeleteCrashes = { deletes++ })
        }
        return GestureFilm(built, clock, into).apply { settle(SETTLE) }
    }

    private fun words(id: Int) = RuntimeEnvironment.getApplication().getString(id)

    private fun GestureFilm.scroll() {
        down(Offset(FINGER_X, LOW))
        slide(Offset(FINGER_X, HIGH), frames = PUSH)
        up()
        settle(SETTLE)
    }

    @Test
    fun everyPartOfTheReportCanBeReadBeforeSharing() {
        val film = film()
        val unread = SampleReport.sections.flatMap { listOf(it.title, it.body) }.toMutableList()
        repeat(PAGES) {
            unread.removeAll { windowTextBounds(activity, it) != null }
            film.scroll()
        }
        unread.removeAll { windowTextBounds(activity, it) != null }
        assertEquals(emptyList<String>(), unread)
    }

    @Test
    fun shareSharesAtOnce() {
        val film = film()
        film.tap(windowTextBounds(activity, words(R.string.bug_report_share))!!.center)
        assertEquals(1, shares)
    }

    @Test
    fun deletingAsksFirst() {
        val film = film()
        film.tap(windowTextBounds(activity, words(R.string.bug_report_delete))!!.center)
        film.settle(SETTLE)
        assertEquals(0, deletes)
        assertNotNull(dialogTextBounds(words(R.string.bug_report_delete_title)))
        // Drawn once: until it is, the sheet has laid nothing out and there is nowhere to tap.
        film.frame()
        film.tap(dialogTextBounds(words(R.string.common_delete))!!.center)
        film.settle(SETTLE)
        assertEquals(1, deletes)
    }

    @Test
    fun withNoCrashOnFileThereIsNothingToDelete() {
        film(BugReportUiState(SampleReport.copy(hasCrashes = false)))
        assertNull(windowTextBounds(activity, words(R.string.bug_report_delete)))
        assertNotNull(windowTextBounds(activity, words(R.string.bug_report_share)))
    }

    /** Before the report is there, there is nothing read to share. */
    @Test
    fun nothingIsSharedBeforeTheReportIsShown() {
        val film = film(BugReportUiState())
        film.tap(windowTextBounds(activity, words(R.string.bug_report_share))!!.center)
        assertEquals(0, shares)
    }

    @Test
    fun theShareSheetGetsTheFileAndLeavesWandaOut() {
        val built = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val uri = Uri.parse("content://wanda/report")
        built.shareBugReport(uri)
        val chooser = shadowOf(built).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(uri, send.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
        assertNull("The text goes in the file only", send.getStringExtra(Intent.EXTRA_TEXT))
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val left = chooser.getParcelableArrayExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, ComponentName::class.java)!!
        assertEquals(listOf(ComponentName(built, MainActivity::class.java)), left.toList())
    }

    @Test
    fun lightInEnglish() = shoot("bug-report-en-light", dark = false)

    @Test
    fun darkInEnglish() = shoot("bug-report-en-dark", dark = true)

    @Test
    @Config(qualifiers = "fr-w411dp-h914dp-420dpi")
    fun lightInFrench() = shoot("bug-report-fr-light", dark = false)

    @Test
    @Config(qualifiers = "fr-w411dp-h914dp-420dpi")
    fun darkInFrench() = shoot("bug-report-fr-dark", dark = true)

    private fun shoot(name: String, dark: Boolean) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val film = film(dark = dark, into = File("build/feature-shots/$name"))
        film.frame(1)
        film.scroll()
        film.scroll()
        film.frame(1)
        // Back to the top, then what asking before a deletion looks like.
        repeat(PAGES) {
            film.down(Offset(FINGER_X, HIGH))
            film.slide(Offset(FINGER_X, LOW), frames = PUSH)
            film.up()
            film.settle(SETTLE)
        }
        film.tap(windowTextBounds(activity, words(R.string.bug_report_delete))!!.center)
        film.settle(SETTLE)
        film.frame(1)
    }
}

private const val SETTLE = 30
private const val PAGES = 5
private const val PUSH = 12
private const val FINGER_X = 540f
private const val LOW = 1900f
private const val HIGH = 700f
