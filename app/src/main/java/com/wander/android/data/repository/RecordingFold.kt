package com.wander.android.data.repository

import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import kotlin.math.abs

/**
 * Which of the user's rows are one song, and which row of each the Library shows.
 *
 * Starts from the matcher's own groups ([RecordingRules.group]: same tags, same length, the user's
 * pins and the fingerprinter's links), then lets a group made only of uploads — lyric videos,
 * music videos, "official audio" — join the song it names whatever its length (see [UploadTitle]).
 * A group with a clean title never joins another one on tags alone, so a live take, a remix or an
 * extended cut stays its own row exactly as before, and a pin from "Séparer" still wins.
 */
internal object RecordingFold {

    /**
     * Every group, the row to show first. Single rows come back as groups of one.
     *
     * [inLibrary] says whether a row is part of the user's own collection, which breaks ties
     * between two clean copies in favour of the one they added.
     */
    fun groups(
        tracks: List<UnifiedTrack>,
        rules: RecordingRules,
        inLibrary: (UnifiedTrack) -> Boolean = { false }
    ): List<List<UnifiedTrack>> {
        val (uploads, clean) = rules.group(tracks)
            .partition { group -> group.all { UploadTitle.isUpload(it.title) } }

        val merged = clean.map { it.toMutableList() }.toMutableList()
        val byKey = HashMap<TrackNormalizer.RecordingKey, MutableList<MutableList<UnifiedTrack>>>()
        fun register(group: MutableList<UnifiedTrack>, keys: Collection<TrackNormalizer.RecordingKey>) {
            for (key in keys) {
                val known = byKey.getOrPut(key) { mutableListOf() }
                if (known.none { it === group }) known += group
            }
        }
        merged.forEach { group -> register(group, group.map(TrackNormalizer::keyOf)) }

        for (upload in uploads) {
            val keys = upload.flatMap(UploadTitle::keysOf).toSet()
            val length = upload.first().durationMs
            val target = keys.flatMap { byKey[it].orEmpty() }
                .distinctBy { System.identityHashCode(it) }
                .filter { group -> group.none { a -> upload.any { b -> rules.splits.isApart(a.id, b.id) } } }
                .minByOrNull { group -> abs(group.first().durationMs - length) }
            if (target != null) {
                target += upload
            } else {
                val group = upload.toMutableList()
                merged += group
                register(group, keys)
            }
        }
        return merged.map { group -> group.sortedWith(keeperOrder(inLibrary)) }
    }

    /** Each folded-away row's id, to the id of the row shown in its place. */
    fun folds(groups: List<List<UnifiedTrack>>): Map<String, String> =
        groups.filter { it.size > 1 }
            .flatMap { group -> group.drop(1).map { it.id to group.first().id } }
            .toMap()

    /**
     * The clean title first, then a copy that plays without a network, then one in the user's own
     * collection, then the usual source ranking.
     */
    private fun keeperOrder(inLibrary: (UnifiedTrack) -> Boolean) =
        compareBy<UnifiedTrack> { UploadTitle.isUpload(it.title) }
            .thenBy { !(it.source == SourceType.LOCAL || it.isDownloaded) }
            .thenBy { !inLibrary(it) }
            .thenBy { it.source.priority }
}
