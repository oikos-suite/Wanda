package com.wander.android.fold

import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.RecordingFold
import com.wander.android.data.repository.RecordingLinkSet
import com.wander.android.data.repository.RecordingRules
import com.wander.android.data.repository.SplitSet

/** A song row for the fold tests: Daft Punk, 5:20, from YouTube Music unless said otherwise. */
internal fun song(
    id: String,
    title: String,
    artist: String = "Daft Punk",
    durationMs: Long = 320_000,
    source: SourceType = SourceType.entries.first { id.startsWith(it.idPrefix) },
    isDownloaded: Boolean = false
) = UnifiedTrack(
    id = id,
    source = source,
    title = title,
    artist = artist,
    durationMs = durationMs,
    isDownloaded = isDownloaded
)

internal fun rules(
    apart: List<Pair<String, String>> = emptyList(),
    linked: List<Pair<String, String>> = emptyList()
) = RecordingRules(SplitSet.of(apart), RecordingLinkSet.of(linked))

/** Each folded-away id to the id shown in its place. */
internal fun foldsOf(
    vararg tracks: UnifiedTrack,
    rules: RecordingRules = RecordingRules.NONE,
    library: Set<String> = emptySet()
): Map<String, String> =
    RecordingFold.folds(RecordingFold.groups(tracks.toList(), rules) { it.id in library })

/** The groups as id lists, the shown row first, in a stable order for comparing. */
internal fun groupsOf(vararg tracks: UnifiedTrack, rules: RecordingRules = RecordingRules.NONE): Set<List<String>> =
    RecordingFold.groups(tracks.toList(), rules).map { group -> group.map { it.id } }.toSet()
