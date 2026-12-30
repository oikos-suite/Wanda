package com.wander.android.core.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StackLineTest {
    private val map = "b4d586142a372c05eb519b57bdb39732ce75a5c60531fb90cf2a2ee62dd4684d"

    @Test
    fun aRenamedFrameKeepsWhatRetraceNeeds() {
        assertEquals("    at a0.b(SourceFile:123)", StackLine.clean("  at a0.b(r8-map-id-$map:123)"))
        assertEquals(
            "    at a0.b(SourceFile:123)",
            StackLine.of(StackTraceElement("a0", "b", "r8-map-id-$map", 123))
        )
        assertEquals(map, ObfuscationMap.idIn("r8-map-id-$map"))
    }

    @Test
    fun aBuildThatIsNotRenamedHasNoMap() = assertNull(ObfuscationMap.id())

    @Test
    fun theUsualFramesComeThroughWhole() {
        val frames = listOf(
            "    at android.os.MessageQueue.nativePollOnce(Native Method)",
            "    at com.wander.android.Player\$play\$1.invokeSuspend(Player.kt:42)",
            "    at androidx.compose.ui.Foo.<init>(Foo.kt:7)",
            "    at com.wander.android.Colour.mix-0d7_KjU(Colour.kt:9)",
            "    at a0.b(Unknown Source:5)"
        )
        assertEquals(frames, frames.map(StackLine::clean))
    }
}
