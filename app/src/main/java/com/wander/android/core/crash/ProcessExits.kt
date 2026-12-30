package com.wander.android.core.crash

import android.app.ActivityManager
import android.app.ActivityManager.RunningAppProcessInfo
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** One time Android saw Wanda stop, and what the main thread was doing if it had frozen. */
internal data class ProcessExit(val summary: String, val freeze: List<String> = emptyList())

/**
 * Android's own record of why Wanda last stopped.
 *
 * The record's description is left out, being free text from the system, and so is a native crash's
 * trace, which is a dump holding pieces of the app's memory.
 */
internal class ProcessExits @Inject constructor(@param:ApplicationContext private val context: Context) {

    /** Newest first; null before Android 11, which keeps no such record. */
    fun recent(): List<ProcessExit>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val manager = context.getSystemService(ActivityManager::class.java)
        var freezes = 0
        return manager.getHistoricalProcessExitReasons(context.packageName, 0, MAX_EXITS).map { exit ->
            val frozen = exit.reason == ApplicationExitInfo.REASON_ANR && freezes++ < MAX_FREEZES
            ProcessExit(summary(exit), if (frozen) mainThread(exit) else emptyList())
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun summary(exit: ApplicationExitInfo): String {
        val at = Instant.ofEpochMilli(exit.timestamp).truncatedTo(ChronoUnit.SECONDS)
        val reason = Reasons.getOrNull(exit.reason) ?: "reason ${exit.reason}"
        val place = when (exit.importance) {
            RunningAppProcessInfo.IMPORTANCE_FOREGROUND -> "on screen"
            RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE -> "playing or working in the background"
            else -> "in the background"
        }
        return "$at $reason, $place, status ${exit.status}"
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun mainThread(exit: ApplicationExitInfo): List<String> = try {
        val trace = exit.traceInputStream?.bufferedReader()?.useLines(AnrTrace::mainThread).orEmpty()
        trace.ifEmpty { listOf("Android kept no trace of it") }
    } catch (e: IOException) {
        listOf("Its trace could not be read (${e.javaClass.simpleName})")
    }

    private companion object {
        const val MAX_EXITS = 10
        const val MAX_FREEZES = 2

        /** `ApplicationExitInfo.REASON_*`, in the order of their values from 0. */
        val Reasons = listOf(
            "unknown reason",
            "closed itself",
            "stopped by a signal",
            "stopped to free memory",
            "crashed",
            "crashed in native code",
            "froze (ANR)",
            "failed to start",
            "a permission changed",
            "used too much battery or processor",
            "closed by the user",
            "the user or profile was stopped",
            "something it depends on stopped",
            "stopped by the system",
            "stopped while frozen in the background",
            "the app was turned off or changed",
            "the app was updated"
        )
    }
}
