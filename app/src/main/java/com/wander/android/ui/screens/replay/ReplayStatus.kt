package com.wander.android.ui.screens.replay

import androidx.annotation.StringRes
import com.wander.android.R
import com.wander.android.data.replay.ReplayReport

/**
 * The year's "relationship status" with its artists, read from how the plays were spread.
 *
 * Checked in this order, the first that fits wins:
 * - **Married**: the number one took at least [MARRIED_SHARE] of every play.
 * - **Love triangle**: the top two were both big and close to each other.
 * - **In a relationship**: the number one took at least [COUPLE_SHARE].
 * - **True to old flames**: almost every artist was already known before the year.
 * - **Heart of an artichoke**: a lot of artists and nobody above [FLING_SHARE].
 * - **Single**: none of the above.
 */
enum class ReplayStatus(@StringRes val title: Int, @StringRes val body: Int) {
    Married(R.string.replay_status_married, R.string.replay_status_married_body),
    Triangle(R.string.replay_status_triangle, R.string.replay_status_triangle_body),
    Couple(R.string.replay_status_couple, R.string.replay_status_couple_body),
    OldFlames(R.string.replay_status_old_flames, R.string.replay_status_old_flames_body),
    Artichoke(R.string.replay_status_artichoke, R.string.replay_status_artichoke_body),
    Single(R.string.replay_status_single, R.string.replay_status_single_body)
}

internal fun soundStatusOf(report: ReplayReport): ReplayStatus {
    val total = report.totalPlays.toDouble().coerceAtLeast(1.0)
    val first = (report.topArtists.getOrNull(0)?.value ?: 0L) / total
    val second = (report.topArtists.getOrNull(1)?.value ?: 0L) / total
    val known = report.totalArtists - report.newArtistsCount
    return when {
        first >= MARRIED_SHARE -> ReplayStatus.Married
        second >= TRIANGLE_SHARE && second >= first * TRIANGLE_CLOSENESS -> ReplayStatus.Triangle
        first >= COUPLE_SHARE -> ReplayStatus.Couple
        report.totalArtists > 0 && known >= report.totalArtists * OLD_FLAMES_SHARE -> ReplayStatus.OldFlames
        report.totalArtists >= ARTICHOKE_ARTISTS && first < FLING_SHARE -> ReplayStatus.Artichoke
        else -> ReplayStatus.Single
    }
}

private const val MARRIED_SHARE = 0.30
private const val TRIANGLE_SHARE = 0.10
private const val TRIANGLE_CLOSENESS = 0.8
private const val COUPLE_SHARE = 0.15
private const val OLD_FLAMES_SHARE = 0.9
private const val ARTICHOKE_ARTISTS = 150
private const val FLING_SHARE = 0.05
