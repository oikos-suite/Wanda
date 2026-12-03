package com.wander.android.data.sources.ytmusic

import java.io.IOException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Extracts the best audio stream URL from a `/player` response.
 *
 * Throws rather than returning null when the response explains itself, so the failure reaches the
 * user as a cause instead of a generic "no audio". Two cases matter:
 *
 * - `playabilityStatus` is not OK — the video is blocked, private, or the request was challenged.
 * - The formats carry `signatureCipher` instead of `url`. Those are still usable — `StreamUrlResolver`
 *   unscrambles them — but a format carrying *neither* is not, and returning one would surface far
 *   downstream as a bare "no playable audio" instead of falling back to the next client variant.
 */
internal fun JsonObject.bestAudioFormat(): JsonObject? {
    val status = path("playabilityStatus", "status").text()
    if (status != null && status != "OK") {
        // `errorScreen` is an object, so reading it as a primitive always yielded null and the
        // user saw a bare status code. The human-readable text is nested inside its renderer.
        val reason = path("playabilityStatus", "reason").text()
            ?: path(
                "playabilityStatus", "errorScreen", "playerErrorMessageRenderer", "reason"
            ).runText()
            ?: path(
                "playabilityStatus", "errorScreen", "playerErrorMessageRenderer", "subreason"
            ).runText()
        throw IOException("YouTube Music will not play this track: $status${reason?.let { " ($it)" }.orEmpty()}")
    }

    val adaptive = path("streamingData", "adaptiveFormats")?.array()?.map { it.jsonObject }.orEmpty()
    val progressive = path("streamingData", "formats")?.array()?.map { it.jsonObject }.orEmpty()
    val audio = (adaptive + progressive).filter {
        it["mimeType"].text()?.startsWith("audio/") == true && it.hasPlayableSource()
    }

    // itag 251 is Opus ~160 kbps: the best quality-per-byte YouTube Music offers.
    return audio.firstOrNull { it["itag"].text() == "251" }
        ?: audio.maxByOrNull { it["bitrate"].text()?.toLongOrNull() ?: 0L }
}

/**
 * The HLS manifest a livestream is served through.
 *
 * A live video has no `adaptiveFormats` and no `formats` at all, so [bestAudioFormat] finds
 * nothing and the caller used to treat that as "unplayable" — the load failed, and ExoPlayer's
 * default response to a failed item is to advance the queue. That is precisely why live tracks
 * looked like they were being skipped.
 */
internal fun JsonObject.hlsManifestUrl(): String? =
    path("streamingData", "hlsManifestUrl").text()?.takeIf { it.isNotBlank() }

/**
 * The visitor session YouTube issued for this request.
 *
 * Every InnerTube response carries one back in its `responseContext`, so the dedicated
 * `visitor_id` endpoint is only the cheapest way to ask for one — the field is read the same way
 * wherever it turns up. See `InnerTubeClient.visitorSession`.
 */
internal fun JsonObject.visitorData(): String? =
    path("responseContext", "visitorData").text()?.takeIf { it.isNotBlank() }

/** Either a ready-to-fetch `url`, or a cipher `StreamUrlResolver` can turn into one. */
internal fun JsonObject.hasPlayableSource(): Boolean =
    !this["url"].text().isNullOrBlank() || !signatureCipher().isNullOrBlank()

/** The obfuscated `s`/`sp`/`url` query blob web clients return in place of a plain `url`. */
internal fun JsonObject.signatureCipher(): String? =
    this["signatureCipher"].text() ?: this["cipher"].text()
