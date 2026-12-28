package com.wander.android.ui.screens.player.lens

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.windowTextBounds
import com.wander.android.ui.theme.WanderTheme
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Words of the song show only where the lyrics are open. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class LensReadoutTest {
    private var isOverLyrics by mutableStateOf(false)
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

    @Test
    fun `the line sung there is named over the lyrics alone`() {
        val song = LensSong(durationMs = 60_000L, refrains = emptyList()) { LINE }
        activity.setContent { WanderTheme { LensReadout(rememberSeekLens(), song, isOverLyrics) } }
        shadowOf(activity.mainLooper).idle()
        assertNotNull(windowTextBounds(activity, "0:00"))
        assertNull(windowTextBounds(activity, LINE))
        isOverLyrics = true
        shadowOf(activity.mainLooper).idle()
        assertNotNull(windowTextBounds(activity, LINE))
    }

    private companion object {
        const val LINE = "The words sung there"
    }
}
