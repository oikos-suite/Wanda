package com.wander.android.core.crash

import android.app.Application
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The recorder writes, and the crash goes on to the system whatever became of the writing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CrashRecorderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val before = Thread.getDefaultUncaughtExceptionHandler()
    private val reached = mutableListOf<Throwable>()
    private val arrived = CountDownLatch(1)
    private val system = Thread.UncaughtExceptionHandler { _, error ->
        reached += error
        arrived.countDown()
    }

    @Before
    fun aSystemHandler() = Thread.setDefaultUncaughtExceptionHandler(system)

    @After
    fun putBack() = Thread.setDefaultUncaughtExceptionHandler(before)

    private val installed get() = CrashFiles(RuntimeEnvironment.getApplication())

    @Test
    fun aCrashIsWrittenDownThenPassedOn() {
        CrashRecorder.install(RuntimeEnvironment.getApplication())
        val error = IllegalStateException(Secrets.first())
        thread(name = "OkHttp ${Secrets.first()}") { throw error }
        assertTrue(arrived.await(5, TimeUnit.SECONDS))
        assertSame(error, reached.single())

        val crash = installed.read().single()
        assertTrue(crash, "Thread: background\njava.lang.IllegalStateException\n" in crash)
        assertEquals(emptyList<String>(), leaksIn(crash))
        val folder = File(RuntimeEnvironment.getApplication().noBackupFilesDir, "crashes")
        assertEquals("The file itself", emptyList<String>(), leaksIn(folder.listFiles()!!.single().readText()))
    }

    /** What no `CoroutineExceptionHandler` takes, kotlinx.coroutines gives to the thread's handler. */
    @Test
    fun aCrashInACoroutineArrivesToo() {
        CrashRecorder.install(RuntimeEnvironment.getApplication())
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { throw IllegalStateException(Secrets.first()) }
        assertTrue(arrived.await(5, TimeUnit.SECONDS))
        val crash = installed.read().single()
        assertTrue(crash, "java.lang.IllegalStateException" in crash)
        assertEquals(emptyList<String>(), leaksIn(crash))
    }

    @Test
    fun theMainThreadIsNamed() {
        CrashRecorder(installed, system).uncaughtException(Thread.currentThread(), IllegalStateException())
        assertTrue("Thread: main" in installed.read().single())
    }

    @Test
    fun aCrashThatCannotBeWrittenIsStillPassedOn() {
        val notAFolder = folder.newFile()
        val error = IllegalStateException()
        CrashRecorder(CrashFiles { notAFolder }, system).uncaughtException(Thread.currentThread(), error)
        assertSame(error, reached.single())
    }

    @Test
    fun evenRunningOutOfMemoryOnTheWayDoesNotStopIt() {
        val error = IllegalStateException()
        CrashRecorder(CrashFiles { throw OutOfMemoryError() }, system).uncaughtException(Thread.currentThread(), error)
        assertSame(error, reached.single())
    }

    /** Installing is on the path of every start: it may not so much as look for the folder. */
    @Test
    fun installingTouchesNoFile() {
        CrashRecorder.install(RuntimeEnvironment.getApplication())
        val data = File(RuntimeEnvironment.getApplication().applicationInfo.dataDir)
        assertTrue(!File(data, "no_backup/crashes").exists())
    }

    @Test
    fun withNobodyToPassACrashOnToItStaysOut() {
        Thread.setDefaultUncaughtExceptionHandler(null)
        CrashRecorder.install(RuntimeEnvironment.getApplication())
        assertNull(Thread.getDefaultUncaughtExceptionHandler())
    }
}
