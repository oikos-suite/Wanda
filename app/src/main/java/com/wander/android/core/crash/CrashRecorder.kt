package com.wander.android.core.crash

import android.content.Context
import android.os.Looper
import android.util.Log
import com.wander.android.BuildConfig
import java.time.Instant

/**
 * Writes down an uncaught exception, then lets the app crash exactly as it would have.
 *
 * Nothing is sent and nothing is asked at the next start: the file waits on the phone for whoever
 * opens Settings › About › Bug report. An exception no coroutine handles ends up here as well,
 * since kotlinx.coroutines hands it to the thread it was running on.
 */
internal class CrashRecorder(
    private val files: CrashFiles,
    private val next: Thread.UncaughtExceptionHandler
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, error: Throwable) {
        try {
            val now = Instant.now()
            val onMainThread = thread === Looper.getMainLooper().thread
            files.add(CrashText.of(error, onMainThread, AppVersion.text(), now), now.toEpochMilli())
        } catch (@Suppress("TooGenericExceptionCaught") failure: Throwable) {
            // Whatever goes wrong here, a full disk or the memory running out again, it is the
            // first crash that has to reach the system.
            Log.w(TAG, "Could not write a crash down: ${failure.javaClass.simpleName}")
        } finally {
            next.uncaughtException(thread, error)
        }
    }

    companion object {
        private const val TAG = "CrashRecorder"

        /**
         * Puts the recorder in front of the system's own handler. It touches no file, so it costs
         * the start nothing. Android always has a handler; where there is none to pass a crash on
         * to, as in a unit test, the recorder stays out rather than swallow it.
         */
        fun install(context: Context) {
            val system = Thread.getDefaultUncaughtExceptionHandler() ?: return
            Thread.setDefaultUncaughtExceptionHandler(CrashRecorder(CrashFiles(context), system))
        }
    }
}

/** This build, said the same way at the head of a report and of each crash, which may be older. */
internal object AppVersion {
    fun text(): String {
        val map = ObfuscationMap.id()?.let { "map $it" } ?: "names not changed"
        return "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), ${BuildConfig.BUILD_TYPE}, $map"
    }
}
