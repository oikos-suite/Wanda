package com.wander.android.core.crash

import android.app.ActivityManager
import android.app.ActivityManager.RunningAppProcessInfo
import android.app.Application
import android.app.ApplicationExitInfo
import android.os.Build
import java.io.IOException
import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowActivityManager.ApplicationExitInfoBuilder
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ProcessExitsTest {
    private val app = RuntimeEnvironment.getApplication()
    private val exits = ProcessExits(app)

    private fun record(reason: Int, trace: InputStream? = null, at: Long = 0) {
        val manager = app.getSystemService(ActivityManager::class.java)
        shadowOf(manager).addApplicationExitInfo(
            ApplicationExitInfoBuilder.newBuilder()
                .setReason(reason)
                .setTimestamp(at)
                .setImportance(RunningAppProcessInfo.IMPORTANCE_FOREGROUND)
                .setDescription(Secrets.first())
                .setProcessName(app.packageName)
                .apply { trace?.let(::setTraceInputStream) }
                .build()
        )
    }

    @Test
    fun aFreezeComesWithItsMainThread() {
        record(ApplicationExitInfo.REASON_ANR, FrozenTrace.byteInputStream(), at = 1_798_623_312_000)
        val exit = exits.recent()!!.single()
        assertEquals("2026-12-30T09:35:12Z froze (ANR), on screen, status 0", exit.summary)
        assertEquals("Main thread: Blocked", exit.freeze.first())
        assertEquals(emptyList<String>(), leaksIn(exit.toString()))
    }

    /** A native crash's trace is a dump with pieces of memory in it: it is not even opened. */
    @Test
    fun aNativeCrashIsOnlyNamed() {
        val untouched = object : InputStream() {
            override fun read(): Int = error("A native crash's trace was read")
        }
        record(ApplicationExitInfo.REASON_CRASH_NATIVE, untouched)
        val exit = exits.recent()!!.single()
        assertEquals("1970-01-01T00:00:00Z crashed in native code, on screen, status 0", exit.summary)
        assertEquals(emptyList<String>(), exit.freeze)
    }

    @Test
    fun aTraceThatCannotBeReadSaysSo() {
        val broken = object : InputStream() {
            override fun read(): Int = throw IOException(Secrets.first())
        }
        record(ApplicationExitInfo.REASON_ANR, broken)
        assertEquals(listOf("Its trace could not be read (IOException)"), exits.recent()!!.single().freeze)
    }

    @Test
    fun everyReasonAndroidKnowsHasWords() {
        val names = mapOf(
            ApplicationExitInfo.REASON_LOW_MEMORY to "stopped to free memory",
            ApplicationExitInfo.REASON_CRASH to "crashed",
            ApplicationExitInfo.REASON_USER_REQUESTED to "closed by the user",
            ApplicationExitInfo.REASON_FREEZER to "stopped while frozen in the background",
            ApplicationExitInfo.REASON_PACKAGE_UPDATED to "the app was updated",
            99 to "reason 99"
        )
        names.keys.forEach { record(it) }
        assertEquals(
            names.values.map { "1970-01-01T00:00:00Z $it, on screen, status 0" }.toSet(),
            exits.recent()!!.map { it.summary }.toSet()
        )
    }

    @Test
    fun beforeAndroid11ThereIsNoRecord() {
        val sdk = Build.VERSION.SDK_INT
        ReflectionHelpers.setStaticField(Build.VERSION::class.java, "SDK_INT", Build.VERSION_CODES.Q)
        try {
            assertNull(exits.recent())
        } finally {
            ReflectionHelpers.setStaticField(Build.VERSION::class.java, "SDK_INT", sdk)
        }
    }
}
