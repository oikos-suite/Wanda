package com.wander.android.ui.screens.settings

import androidx.annotation.StringRes
import com.wander.android.R
import com.wander.android.core.audio.fingerprint.AnalysisFailure
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.FingerprintStatus

/** One track, what has been measured about it, and why its last try failed if it is not done. */
@androidx.compose.runtime.Immutable
internal data class FingerprintRow(
    val track: UnifiedTrack,
    val status: FingerprintStatus,
    /** Null for a song that is measured, or that has not failed yet. */
    val failure: AnalysisFailure? = null
)

/**
 * One group of tracks that share a reason to be looked at together.
 *
 * Split by source because each fails for its own reasons and the fix is different. A local file
 * that will not measure has a codec this device cannot decode. A streamed track that will not
 * measure was almost certainly never *reached*. Lumping them together turns two answerable
 * questions into one shrug.
 */
@androidx.compose.runtime.Immutable
internal data class FingerprintSection(
    val source: SourceType,
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    /** Why this group fills in slowly, or fails: shown once the group is opened. */
    @StringRes val detail: Int,
    val rows: List<FingerprintRow>
) {
    val indexed: Int = rows.count { it.status == FingerprintStatus.INDEXED }

    /** How many of this group's songs failed, by reason, in [AnalysisFailure] order. */
    val failures: Map<AnalysisFailure, Int> = failuresOf(rows)
}

/** The songs of [rows] that failed, counted by reason, in [AnalysisFailure] order. */
internal fun failuresOf(rows: List<FingerprintRow>): Map<AnalysisFailure, Int> {
    val counts = rows.mapNotNull { it.failure }.groupingBy { it }.eachCount()
    return AnalysisFailure.entries.mapNotNull { reason -> counts[reason]?.let { reason to it } }.toMap()
}

/**
 * [rows] grouped by source: your own server first, then this phone, then what is streamed, the
 * order of the settings' sources. Every source present gets a group, so the groups always add up
 * to the total above them; a source with no strings of its own goes under "Other sources".
 */
internal fun sectionsOf(rows: List<FingerprintRow>): List<FingerprintSection> {
    val byGroup = rows.groupBy { row -> SECTIONS.firstOrNull { it.source == row.track.source } ?: OTHER }
    return (SECTIONS + OTHER).mapNotNull { group ->
        byGroup[group]?.let { rows ->
            FingerprintSection(rows.first().track.source, group.title, group.subtitle, group.detail, rows)
        }
    }
}

/** One measured source's title, subtitle, and the reason it fills in as it does. */
private class SectionStrings(
    val source: SourceType?,
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    @StringRes val detail: Int
)

private val SECTIONS = listOf(
    SectionStrings(
        SourceType.NAVIDROME,
        R.string.fp_source_server,
        R.string.fp_source_server_sub,
        R.string.fp_section_navidrome_sub
    ),
    SectionStrings(
        SourceType.LOCAL,
        R.string.fp_source_local,
        R.string.fp_section_on_device,
        R.string.fp_section_on_device_sub
    ),
    SectionStrings(
        SourceType.DEEZER,
        R.string.fp_source_deezer,
        R.string.fp_source_deezer_sub,
        R.string.fp_section_deezer_sub
    ),
    SectionStrings(
        SourceType.YTMUSIC,
        R.string.fp_source_online,
        R.string.fp_source_online_sub,
        R.string.fp_section_external_sub
    )
)

private val OTHER = SectionStrings(
    null,
    R.string.fp_source_other,
    R.string.fp_source_other_sub,
    R.string.fp_section_other_sub
)
