package com.wander.android.ui.screens.player.lyrics

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.theme.WanderTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The clock is dark over a light page, and white over the shaded top of a cover. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class LitStatusBarTest {
    private var isLit by mutableStateOf(false)
    private var shown by mutableFloatStateOf(1f)
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    private val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)

    private fun assertDarkIcons(expected: Boolean) {
        shadowOf(activity.mainLooper).idle()
        assertEquals(expected, bars.isAppearanceLightStatusBars)
    }

    @Test
    fun `the icons follow the cover in the light theme`() {
        bars.isAppearanceLightStatusBars = true
        activity.setContent { WanderTheme(darkTheme = false) { LitStatusBar(isLit) { shown } } }
        assertDarkIcons(true)
        isLit = true
        assertDarkIcons(false)
        shown = 0.5f
        assertDarkIcons(true)
    }

    @Test
    fun `the dark theme's icons are left alone`() {
        bars.isAppearanceLightStatusBars = false
        activity.setContent { WanderTheme(darkTheme = true) { LitStatusBar(isLit) { shown } } }
        isLit = true
        assertDarkIcons(false)
        isLit = false
        assertDarkIcons(false)
    }
}
