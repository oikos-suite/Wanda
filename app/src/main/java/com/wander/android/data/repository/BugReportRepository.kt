package com.wander.android.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.wander.android.core.crash.CrashFiles
import com.wander.android.core.crash.ProcessExit
import com.wander.android.core.crash.ProcessExits
import com.wander.android.data.report.BugReport
import com.wander.android.data.report.MusicFacts
import com.wander.android.data.report.PhoneFacts
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Builds the bug report, and puts it where the share sheet can read it.
 *
 * There is no network code here and there must never be: the person reads the report, and sends it
 * themselves, with an app of their choosing, or not at all.
 */
class BugReportRepository @Inject internal constructor(
    @param:ApplicationContext private val context: Context,
    private val phone: PhoneFacts,
    private val music: MusicFacts,
    private val exits: ProcessExits,
    private val crashes: CrashFiles
) {
    suspend fun build(): Result<BugReport> = withContext(Dispatchers.IO) {
        try {
            val saved = crashes.read()
            val stops = exits.recent()
            Result.success(
                BugReport(
                    sections = listOf(
                        BugReport.Section("Wanda and the phone", phone.lines().joinToString("\n")),
                        BugReport.Section("Music and playback", music.lines().joinToString("\n")),
                        BugReport.Section("The last times Wanda stopped, by Android's record", stopped(stops))
                    ) + stops.orEmpty().filter { it.freeze.isNotEmpty() }.map { stop ->
                        BugReport.Section("Freeze, ${stop.summary}", stop.freeze.joinToString("\n"))
                    } + saved.mapIndexed { index, crash ->
                        BugReport.Section("Crash ${index + 1} of ${saved.size}", crash)
                    },
                    hasCrashes = saved.isNotEmpty()
                )
            )
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    private fun stopped(stops: List<ProcessExit>?): String = when {
        stops == null -> "Not recorded before Android 11"
        stops.isEmpty() -> "Nothing recorded"
        else -> stops.joinToString("\n") { it.summary }
    }

    /** Writes [report], exactly as it was shown, over the last one shared, and returns a URI to grant. */
    suspend fun shareableFile(report: BugReport): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val file = sharedFile()
            file.parentFile?.mkdirs()
            file.writeText(report.text)
            Result.success(FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file))
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    /** Deletes the crashes on file and the copy of the last report shared, which may hold them. */
    suspend fun deleteCrashes(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            crashes.deleteAll()
            val shared = sharedFile()
            if (shared.exists() && !shared.delete()) throw IOException("The shared report could not be deleted")
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    private fun sharedFile() = File(File(context.cacheDir, DIRECTORY), FILE_NAME)

    /** Must match the `<provider>` authority and `res/xml/bug_report_share_paths.xml`. */
    private companion object {
        const val AUTHORITY_SUFFIX = ".bugreportshare"
        const val DIRECTORY = "bugreport"
        const val FILE_NAME = "wanda-bug-report.txt"
    }
}
