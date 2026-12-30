package com.wander.android.core.crash

/** What must never reach a crash file or a report, as exceptions and thread names really carry it. */
internal val Secrets = listOf(
    "https://music.example.org/rest/stream.view?id=42&u=karim&t=26719a1196d2a940705a59634eb18eab&s=c19b2d",
    "Unable to resolve host \"music.example.org\": No address associated with hostname",
    "Failed to connect to /192.168.1.14:4533",
    "failed to connect to /[2001:db8:85a3::8a2e:370:7334]:443 (port 443) from /fe80::1%wlan0",
    "query=Ch%C3%A2teau%20de%20sable%26token%3DeyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJrIn0.dBjftJeZ4CVP",
    "/storage/emulated/0/Music/Barbara/L'Aigle noir.flac: open failed: ENOENT (No such file or directory)",
    "karim.b+wanda@example.org is not a member",
    "Key \"navidrome:tr-9f8e7d\" was already used",
    "no such column: aigle (code 1 SQLITE_ERROR): SELECT * FROM tracks WHERE title MATCH 'aigle noir'",
    "L’Aigle noir\nCaused by: Barbara"
)

/** Pieces of [Secrets], each enough on its own to give something away. */
private val Fragments = listOf(
    "example", "music.", "karim", "26719a", "c19b2d", "192.168", "4533", "2001", "db8", "7334", "fe80", "wlan",
    "Ch%C3", "sable", "eyJ", "dBjft", "/storage", "emulated", "Barbara", "barbara", "Aigle", "aigle", "flac",
    "navidrome", "tr-9f", "SELECT", "http", "://", "@", "?", "%"
)

internal fun leaksIn(text: String): List<String> = Fragments.filter { it in text }
