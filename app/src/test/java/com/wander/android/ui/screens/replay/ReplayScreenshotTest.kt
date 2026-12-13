package com.wander.android.ui.screens.replay

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.theme.WanderTheme
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Renders every Replay card as the phone shows it, at a Pixel's 1080 × 2400, into
 * `app/build/replay-shots/`. For looking at, not asserting on: it only runs with `REPLAY_SHOTS` set,
 * which the replay screenshots workflow does.
 *
 * Drawn still, the way a shared card is, since a screenshot of a card mid-animation says little.
 * Robolectric has neither the downloadable fonts nor network pictures, so the type is the
 * platform's fallback and faces and covers are their initials.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReplayScreenshotTest {
    @Test
    fun everyCard() {
        assumeTrue(System.getenv("REPLAY_SHOTS") != null)
        val report = ReplayShotFixture.report
        val deck = buildReplayDeck(report)
        val state = ReplayUiState(
            year = report.year,
            years = ReplayShotFixture.years,
            isLoading = false,
            deck = deck,
            report = report
        )
        val out = File("build/replay-shots").apply { mkdirs() }
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        deck.forEachIndexed { index, card ->
            activity.setContent {
                WanderTheme(dynamicColor = false, darkTheme = false, reduceMotion = true) {
                    MaterialExpressiveTheme(
                        colorScheme = ReplayColorScheme,
                        motionScheme = MaterialTheme.motionScheme,
                        shapes = MaterialTheme.shapes,
                        typography = MaterialTheme.typography
                    ) {
                        ReplayShot(card, index, state)
                    }
                }
            }
            ShadowLooper.idleMainLooper(SETTLE_MS, TimeUnit.MILLISECONDS)
            val view = activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File(out, "%02d-%s.png".format(index + 1, card::class.simpleName)).outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it)
            }
        }
    }
}

/** The story screen's layers for one card, laid out as `ReplayStoryScaffold` lays them out. */
@Composable
private fun ReplayShot(card: ReplayCard, index: Int, state: ReplayUiState) {
    val accent = replayPaletteFor(card).accent
    val layer = rememberGraphicsLayer()
    val footer = stringResource(R.string.replay_share_footer, state.year, stringResource(R.string.app_name))
    val song = state.report?.let { songFor(card, it, index).song }

    CompositionLocalProvider(
        LocalContentColor provides accent,
        LocalReplayContainer provides ReplayInk
    ) {
        Box(modifier = Modifier.fillMaxSize().background(ReplayInk)) {
            Box(
                modifier = Modifier.fillMaxSize().replayCapture(
                    layer = layer,
                    footer = footer,
                    measurer = rememberTextMeasurer(),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    background = { ReplayInk },
                    content = { accent }
                )
            ) {
                ReplayAurora(place = replayPaletteFor(card).aurora)
                ReplayCardContent(card, state, NoActions)
            }
            ReplayProgressRail(
                cardCount = state.deck.size,
                currentIndex = index,
                currentProgress = { HALFWAY },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            ReplayYearPicker(
                year = state.year,
                years = state.years,
                onSelect = {},
                modifier = Modifier.padding(start = 16.dp, top = 24.dp)
            )
            ReplayStoryControls(
                isPaused = false,
                container = ReplayInk,
                canPause = index != state.deck.lastIndex,
                onTogglePause = {},
                onClose = {},
                isMuted = false,
                onToggleMute = {},
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 20.dp)
            )
            if (index != state.deck.lastIndex) {
                ReplayShareButton(
                    onShare = {},
                    ink = ReplayInk,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }
            ReplayNowPlayingPill(
                song = song,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp)
            )
        }
    }
}

private val NoActions = ReplayCardActions(
    onSave = {},
    onSaveAndPurge = {},
    onDone = {},
    onPlayGenre = {}
)

private const val SETTLE_MS = 2_000L
private const val HALFWAY = 0.5f
private const val PNG_QUALITY = 100
