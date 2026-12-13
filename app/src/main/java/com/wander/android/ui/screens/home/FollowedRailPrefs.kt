package com.wander.android.ui.screens.home

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether each followed artist has been opened since their latest release, so its "New" pill goes.
 * Keyed by the release's catalogue position, so the next release brings the pill back.
 *
 * Plain preferences: none of this is a secret, and it is one device's own reading habit.
 */
@Singleton
class FollowedRailPrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun seen(artistId: String): Long = prefs.getLong(KEY_SEEN + artistId, 0L)

    fun markSeen(artistId: String, release: Long) = prefs.edit { putLong(KEY_SEEN + artistId, release) }

    private companion object {
        const val PREFS_NAME = "followed_rail"
        const val KEY_SEEN = "seen_"
    }
}
