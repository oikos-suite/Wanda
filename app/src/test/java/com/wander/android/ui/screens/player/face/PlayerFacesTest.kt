package com.wander.android.ui.screens.player.face

import androidx.compose.animation.core.tween
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerFacesTest {
    /** Every frame at once: each movement is over as soon as it is asked for. */
    private val frames = object : MonotonicFrameClock {
        private var now = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            now += 16_000_000L
            return onFrame(now)
        }
    }
    private val motion = FaceMotion(tween(100), tween(100), tween(100))
    private val faces = PlayerFaces(PlayerFace.COVER, CoroutineScope(Dispatchers.Unconfined + frames), motion)

    @Test
    fun `a button brings its face up and takes it back down`() {
        faces.toggle(PlayerFace.QUEUE)
        assertEquals(1f, faces.open)
        assertTrue(faces.isQueueShown)
        assertFalse(faces.isLyricsShown)
        faces.toggle(PlayerFace.QUEUE)
        assertEquals(0f, faces.open)
        assertFalse(faces.isOut)
    }

    @Test
    fun `one face turns into the other with the cover staying in its corner`() {
        faces.show(PlayerFace.QUEUE)
        faces.show(PlayerFace.LYRICS)
        assertEquals(1f, faces.open)
        assertEquals(1f, faces.turn)
        assertTrue(faces.isLyricsShown)
        assertFalse(faces.isQueueShown)
    }

    @Test
    fun `from the cover the queue comes as itself, even after the lyrics`() {
        faces.show(PlayerFace.LYRICS)
        faces.show(PlayerFace.COVER)
        faces.pullQueue(0.1f)
        assertEquals(0f, faces.turn)
        assertFalse(faces.isLyricsShown)
    }

    @Test
    fun `letting go of the queue goes where it was headed`() {
        faces.pullQueue(0.2f)
        faces.releaseQueue(velocity = 0f)
        assertEquals(PlayerFace.COVER, faces.face)
        faces.pullQueue(0.2f)
        faces.releaseQueue(velocity = 3f)
        assertEquals(PlayerFace.QUEUE, faces.face)
        assertEquals(1f, faces.open)
    }

    @Test
    fun `the player put down has its cover back`() {
        faces.show(PlayerFace.LYRICS)
        faces.reset()
        assertEquals(PlayerFace.COVER, faces.face)
        assertFalse(faces.isOut)
    }
}
