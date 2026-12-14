package com.wander.android.ui.screens.stats

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import com.wander.android.R
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.components.windowTextBounds
import java.io.File
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films the statistics page arriving and changing week, at a Pixel's 1080 × 2400 in French, into
 * `app/build/feature-shots/`: the skeleton gives way to the report block by block, then "Earlier"
 * rolls the figures and regrows the bars. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatsDetailsScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun reportArrivesThenTheWeekBefore() {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val state = mutableStateOf(StatsUiState())
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { StatsShotPage(state) }
        val film = GestureFilm(activity, clock, File(out, "stats-arrivee-puis-semaine-precedente"))
        film.settle(SETTLE)
        film.frame(LOADING)
        state.value = StatsUiState(report = shotReport(earlier = false), isLoading = false)
        film.frame(ARRIVAL)
        val earlier = RuntimeEnvironment.getApplication().getString(R.string.stats_earlier)
        film.tap(checkNotNull(windowTextBounds(activity, earlier)) { "No \"$earlier\"" }.center)
        film.frame(ARRIVAL)
    }
}

private const val SETTLE = 12
private const val LOADING = 24
private const val ARRIVAL = 75
