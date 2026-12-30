package com.wander.android.ui.screens.settings

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.entity.HistoryEntity
import com.wander.android.core.database.foldDatabase
import com.wander.android.core.database.foldRow
import com.wander.android.core.sync.ScrobbleForwardScheduler
import com.wander.android.core.work.HistoryImportScheduler
import com.wander.android.data.repository.ScrobbleForwarding
import com.wander.android.data.sources.scrobble.LastFmServer
import com.wander.android.data.sources.scrobble.ListenBrainzClient
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.components.windowTextBounds
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films the scrobbling services and the history import, in French and in English, into
 * `app/build/feature-shots/`: the notice left once Last.fm refuses the user's key, the dialog that
 * asks for one, and the import's sheet. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = FRENCH)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScrobblingScreenshotTest {
    private val db = foldDatabase()

    @After
    fun close() {
        forgetShotCovers()
        db.close()
    }

    @Test
    fun keyRefused() = film("scrobbling-cle-refusee", keyRefused = true, tap = null)

    @Test
    fun askingForAKey() = film("scrobbling-cle", keyRefused = false, tap = R.string.scrobbling_lastfm)

    @Test
    @Config(qualifiers = ENGLISH)
    fun askingForAKeyInEnglish() = film("scrobbling-key", keyRefused = false, tap = R.string.scrobbling_lastfm)

    @Test
    @Config(qualifiers = ENGLISH)
    fun keyRefusedInEnglish() = film("scrobbling-key-refused", keyRefused = true, tap = null)

    @Test
    fun importing() = film("scrobbling-import", keyRefused = false, tap = R.string.history_import_title)

    private fun film(name: String, keyRefused: Boolean, tap: Int?) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val context = RuntimeEnvironment.getApplication()
        val server = LastFmServer()
        if (keyRefused) server.refuse(INVALID_KEY) else server.storage.clearAllCredentials()
        val forwarding = ScrobbleForwarding(
            db.historyDao(), server.storage, ListenBrainzClient(server.http), server.client
        )
        runBlocking {
            db.trackDao().upsertTracks(listOf(foldRow("local:t1", "Around the World")))
            db.historyDao().recordHistory(HistoryEntity(trackId = "local:t1", playedAt = 1_000_000))
            forwarding.forward()
        }
        val scrobbling = ScrobblingViewModel(forwarding, ScrobbleForwardScheduler(context), server.storage)
        val importing = HistoryImportViewModel(HistoryImportScheduler(context), server.storage)

        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) {
            ShotFrame(dark = false) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 40.dp)
                ) {
                    ScrobblingSection(scrobbling)
                    HistoryImportSection(importing)
                }
            }
        }
        val film = GestureFilm(activity, clock, File("build/feature-shots", name))
        film.settle(SETTLE)
        tap?.let {
            val row = checkNotNull(windowTextBounds(activity, context.getString(it))) { "Nothing to tap" }
            film.tap(row.center)
            film.settle(SETTLE)
        }
        film.frame()
    }
}

private const val FRENCH = "fr-w411dp-h914dp-420dpi"
private const val ENGLISH = "en-w411dp-h914dp-420dpi"
private const val INVALID_KEY = 10
private const val SETTLE = 30
