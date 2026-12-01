package com.wander.android.ui.screens.home

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What this device has already shown of each followed artist's latest release: whether its halo
 * has turned, and whether the artist has been opened since. Keyed by the release's catalogue
 * position, so the next release starts both over.
 *
 * Plain preferences: none of this is a secret, and it is one device's own reading habit.
 */
@Singleton
class FollowedRailPrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun seen(artistId: String): Long = prefs.getLong(KEY_SEEN + artistId, 0L)

    fun markSeen(artistId: String, release: Long) = prefs.edit { putLong(KEY_SEEN + artistId, release) }

    fun turned(artistId: String): Long = prefs.getLong(KEY_TURNED + artistId, 0L)

    fun markTurned(artistId: String, release: Long) = prefs.edit { putLong(KEY_TURNED + artistId, release) }

    private companion object {
        const val PREFS_NAME = "followed_rail"
        const val KEY_SEEN = "seen_"
        const val KEY_TURNED = "turned_"
    }
}
