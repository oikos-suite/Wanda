package com.wander.android.core.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnrTraceTest {
    private fun read(trace: String) = AnrTrace.mainThread(trace.lineSequence())

    @Test
    fun theMainThreadThenTheOneItWaitsFor() {
        val lines = read(FrozenTrace)
        assertEquals(
            listOf(
                "Main thread: Blocked",
                "    at com.wander.android.core.playback.QueueStore.save(QueueStore.kt:51)",
                "    - waiting to lock com.wander.android.core.playback.QueueStore, held by thread 23",
                "    at android.os.Handler.dispatchMessage(Handler.java:106)",
                "    at android.os.Looper.loop(Looper.java:288)",
                "Thread 23: Native",
                "    native libc.so (read)",
                "    native libjavacore.so (Linux_readBytes)",
                "    at libcore.io.Linux.readBytes(Native Method)",
                "    - locked com.wander.android.core.playback.QueueStore"
            ),
            lines
        )
    }

    /** Thread names, the install path, the command line and the lock's address are all in the original. */
    @Test
    fun nothingElseOfTheTraceComesAlong() {
        val text = read(FrozenTrace).joinToString("\n")
        assertEquals(emptyList<String>(), leaksIn(text))
        for (piece in listOf("OkHttp", "/data", "base.apk", "0x", "Pixel", "sysTid", "Cmd line")) {
            assertTrue("$piece in:\n$text", piece !in text)
        }
    }

    @Test
    fun threadsHoldingEachOthersLocksEnd() {
        val lines = read(
            """
            "main" prio=5 tid=1 Blocked
              - waiting to lock <0x01> (a a0.A) held by thread 7
            
            "x" prio=5 tid=7 Blocked
              - waiting to lock <0x02> (a a0.B) held by thread 1
            """.trimIndent()
        )
        assertEquals(listOf("Main thread: Blocked", "Thread 7: Blocked"), lines.filter { it.first() != ' ' })
    }

    @Test
    fun aTraceWithoutAMainThreadIsEmpty() = assertEquals(emptyList<String>(), read("----- pid 1 -----\n\nhello"))
}

/** Shaped as ART writes it, with a secret everywhere one has room to be. */
internal val FrozenTrace = """
----- pid 21811 at 2026-12-30 09:35:12.000000000+0100 -----
Cmd line: com.wander.android
Build fingerprint: 'google/husky/husky:15/Pixel/1:user/release-keys'
ClassLoader #0: dalvik.system.PathClassLoader; [/data/app/~~kY3==/com.wander.android-q1==/base.apk]
suspend all histogram:	Sum: 1.2ms

"Signal Catcher" daemon prio=10 tid=6 Runnable
  | group="system" sCount=0 ucsCount=0 flags=0 obj=0x12c00000 self=0x7a1
  native: #00 pc 0000000000538b30  /apex/com.android.art/lib64/libart.so (art::DumpNativeStack(int)+80)

"main" prio=5 tid=1 Blocked
  | group="main" sCount=1 ucsCount=0 flags=1 obj=0x72a5 self=0x7a2
  | sysTid=21811 nice=-10 cgrp=top-app sched=0/0 handle=0x7bd
  | held mutexes=
  at com.wander.android.core.playback.QueueStore.save(QueueStore.kt:51)
  - waiting to lock <0x0a1b2c3d> (a com.wander.android.core.playback.QueueStore) held by thread 23
  at android.os.Handler.dispatchMessage(Handler.java:106)
  at android.os.Looper.loop(Looper.java:288)
  | from https://music.example.org/rest/ping?u=karim

"OkHttp https://music.example.org/..." daemon prio=5 tid=23 Native
  | group="main" sCount=1 ucsCount=0 flags=1 obj=0x12c1 self=0x7a3
  native: #00 pc 00000000000a1b2c  /apex/com.android.runtime/lib64/bionic/libc.so (read+8) (BuildId: 01331f74b0bb2cb958bdc15282b8ec7b)
  native: #01 pc 0000000000028b30  /data/app/~~kY3==/com.wander.android-q1==/base.apk!libjavacore.so (Linux_readBytes+100)
  at libcore.io.Linux.readBytes(Native method)
  - locked <0x0a1b2c3d> (a com.wander.android.core.playback.QueueStore)

"DefaultDispatcher-worker-1 karim@example.org" daemon prio=5 tid=24 Waiting
  at jdk.internal.misc.Unsafe.park(Native method)
""".trimStart()
