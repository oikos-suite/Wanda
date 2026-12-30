package com.wander.android.core.crash

/**
 * Which R8 mapping turns this build's stack traces back into source names.
 *
 * R8 writes the mapping's id in place of every source file name, so any frame of our own code
 * carries it. It is the `pg_map_id` at the head of the `mapping-vX.Y.Z.txt.gz` attached to the
 * release (see `release-apk.yml`), which is how a report is matched with the right file.
 */
internal object ObfuscationMap {
    private val Marker = Regex("r8-map-id-([0-9a-f]{7,64})")

    /** Null in a build R8 did not rename, whose traces read as they are. */
    fun id(): String? =
        Thread.currentThread().stackTrace.firstNotNullOfOrNull { frame -> frame.fileName?.let(::idIn) }

    fun idIn(sourceFile: String): String? = Marker.matchEntire(sourceFile)?.groupValues?.get(1)
}
