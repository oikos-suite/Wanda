package com.wander.android.ui.theme

import androidx.compose.ui.graphics.Color
import com.wander.android.core.database.KeystoreRobolectricRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Which of a cover's colours the app and the player's page take. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class CoverSeedTest {
    private val black = Color(0xFF080808)
    private val red = Color(0xFFE81820)
    private val sky = Color(0xFFB0C0E8)
    private val lilac = Color(0xFFA0A0D8)
    private val purple = Color(0xFF784090)
    private val pink = Color(0xFFF880C0)

    private fun leadOf(vararg tints: Pair<Color, Int>) =
        leadingColor(tints.map { (color, share) -> Tint(color, share.toFloat()) })

    @Test
    fun aSmallVividMarkDoesNotColourAPaleCover() = assertEquals(sky, leadOf(sky to 40, lilac to 20, red to 3))

    @Test
    fun aSpeckLeavesABlackCoverBlack() = assertEquals(black, leadOf(black to 990, red to 10))

    @Test
    fun aVividColourWithRoomLeadsABlackCover() = assertEquals(red, leadOf(black to 90, red to 10))

    @Test
    fun theColourWithMostRoomLeadsAMoreVividOne() = assertEquals(purple, leadOf(purple to 30, pink to 15))

    @Test
    fun aCoverWithNothingInItHasNoColour() = assertNull(leadOf())
}
