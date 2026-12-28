package com.wander.android.ui.screens.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import com.wander.android.R
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.dialogTextBounds
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import java.io.File
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The vault's own dialog on a small phone set in large type, where none of it fits at once. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w320dp-h480dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VaultDoorDialogTest {
    @get:Rule
    val folder = TemporaryFolder()

    @After
    fun forgetCovers() = forgetShotCovers()

    private var kept = false

    private fun film(door: VaultDoor): GestureFilm {
        RuntimeEnvironment.setFontScale(LARGE_TYPE)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) {
            ShotFrame(dark = false) {
                VaultDoorDialog(door, onDismiss = {}) {
                    VaultDoorContent(door, onUnlock = {}, onKeepCode = { kept = true }, onRetry = {})
                }
            }
        }
        return GestureFilm(activity, clock, File(folder.root, "frames")).apply { settle(SETTLE) }
    }

    private fun bounds(text: Int) =
        checkNotNull(dialogTextBounds(RuntimeEnvironment.getApplication().getString(text))) { "Not in the dialog" }

    /** The code is shown once and opens nothing until this button says it was written down. */
    @Test
    fun theButtonUnderTheCodeCanBeReached() {
        val film = film(VaultDoor.NewCode("7K2M-QX9D-4HTR-W0NB-83FC"))
        assertFalse("All of it fits, so nothing is proved", bounds(R.string.vault_code_kept).height >= BUTTON)

        val finger = bounds(R.string.vault_code_message).center
        repeat(PUSHES) {
            film.down(finger)
            film.slide(finger - Offset(0f, PUSH), frames = 6)
            film.up()
            film.settle(SETTLE)
        }
        val button = bounds(R.string.vault_code_kept)
        assertTrue("Still out of reach: $button", button.height >= BUTTON)
        film.tap(button.center)
        film.settle(SETTLE)
        assertTrue(kept)
    }
}

private const val LARGE_TYPE = 2f

/** The least a Material button measures, at one pixel to the dp. */
private const val BUTTON = 40f
private const val PUSHES = 4
private const val PUSH = 120f
private const val SETTLE = 30
