package com.wander.android.core.crash

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

/**
 * The last few crashes, one small file each, in the app's private storage and out of any backup.
 *
 * They hold no account and nothing about what was played (see [CrashText]), so signing out of one
 * service leaves them; "Forget all credentials" takes them too.
 */
internal class CrashFiles(private val directory: () -> File) {

    /** The folder is only looked up when it is needed: the recorder is built before the app is. */
    @Inject constructor(@ApplicationContext context: Context) : this({ File(context.noBackupFilesDir, DIRECTORY) })

    /** Keeps [crash], and drops all but the newest of the others. */
    @Throws(IOException::class)
    fun add(crash: String, atMillis: Long) {
        val folder = directory()
        folder.mkdirs()
        val file = File(folder, "$atMillis$EXTENSION")
        file.writeText(crash)
        // The new file is kept by name: a clock set back would make it look like the oldest.
        newestFirst().filter { it != file }.drop(KEPT - 1).forEach(File::delete)
    }

    /** What is kept, newest first. */
    @Throws(IOException::class)
    fun read(): List<String> = newestFirst().map { CrashText.reread(it.readText()) }.filter(String::isNotEmpty)

    @Throws(IOException::class)
    fun deleteAll() {
        val left = newestFirst().filterNot(File::delete)
        if (left.isNotEmpty()) throw IOException("${left.size} crash files could not be deleted")
    }

    private fun newestFirst(): List<File> = directory().listFiles().orEmpty()
        .mapNotNull { file -> file.name.removeSuffix(EXTENSION).toLongOrNull()?.let { it to file } }
        .sortedByDescending { it.first }
        .map { it.second }

    companion object {
        const val KEPT = 3
        private const val DIRECTORY = "crashes"
        private const val EXTENSION = ".txt"
    }
}
