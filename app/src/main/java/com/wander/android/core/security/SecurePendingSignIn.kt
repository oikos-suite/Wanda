package com.wander.android.core.security

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A sign-in that went to the browser: where to, and what its answer has to match. */
@Serializable
internal data class PendingSignIn(val server: String, val verifier: String, val state: String)

/**
 * The one sign-in waiting for its answer from the browser, if there is one.
 *
 * Written down, encrypted like every credential here, because Android readily ends an app that
 * sits behind a browser: kept in memory, a sign-in would often come back to an app that had
 * forgotten asking for it.
 */
internal class SecurePendingSignIn(private val prefs: SharedPreferences) {
    var value: PendingSignIn?
        get() = prefs.getString(KEY_PENDING_SIGN_IN, null)?.let { Json.decodeFromString<PendingSignIn>(it) }
        set(value) = prefs.edit {
            if (value == null) {
                remove(KEY_PENDING_SIGN_IN)
            } else {
                putString(KEY_PENDING_SIGN_IN, Json.encodeToString(PendingSignIn.serializer(), value))
            }
        }
}
