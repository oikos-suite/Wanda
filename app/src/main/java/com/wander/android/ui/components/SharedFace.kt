package com.wander.android.ui.components

/** The key a friend's face travels under, from their row to the top of their page. */
fun personFaceKey(username: String): String = "face:person:${username.lowercase()}"

/** The same, for an artist's portrait on its way to the artist's page. */
fun artistFaceKey(name: String): String = "face:artist:${name.lowercase()}"

/**
 * A face's corner for [sharedArtwork]: the whole round. A person's cookie and a followed artist's
 * portrait both clip themselves; a round flight keeps their outline whole while they travel.
 */
const val FACE_ARTWORK_CORNER = 0.5f
