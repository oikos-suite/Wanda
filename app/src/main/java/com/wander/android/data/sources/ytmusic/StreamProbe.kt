package com.wander.android.data.sources.ytmusic

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Asks googlevideo for the first byte of a freshly minted stream URL, before the player gets it.
 *
 * Some URLs YouTube hands out are refused from their first byte — measured Dec 2026, about one
 * VISIONOS URL in eight on a connection whose address moved between the `/player` call and the
 * fetch, and the refusal was always the same on the one-byte probe as on the whole download. Given
 * to the player as they are, each surfaced as "Stream expired". Caught here, a fresh one is asked
 * for instead. zemer-app validates its URLs the same way before playing them.
 *
 * Only a 403 or 410 counts as a refusal. A failure to connect at all is the network, and is
 * thrown: the media fetch would fail the same way, and the caller reports it as it is.
 */
@Singleton
class StreamProbe @Inject constructor(private val okHttpClient: OkHttpClient) {

    suspend fun refuses(url: String, headers: Map<String, String>): Boolean = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .apply { headers.forEach { (name, value) -> header(name, value) } }
            .header("Range", "bytes=0-0")
            .build()
        okHttpClient.newCall(request).execute().use { response -> response.code in REFUSED }
    }

    private companion object {
        val REFUSED = setOf(403, 410)
    }
}
