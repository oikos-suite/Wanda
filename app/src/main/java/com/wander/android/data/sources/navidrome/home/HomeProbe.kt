package com.wander.android.data.sources.navidrome.home

import com.wander.android.core.network.HttpClientFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl
import okhttp3.Request

/** Whether a music server answers at an address. */
fun interface HomeProbe {
    suspend fun answers(home: HttpUrl): Boolean
}

/**
 * Asks for a Subsonic `ping` and gives no name, token or salt.
 *
 * A Subsonic server refuses that in its own words, a `subsonic-response`, and the refusal is all
 * that is wanted: a printer or a router's page at that address does not speak it. Nothing is signed
 * because the client is built from the bare one, without the app's signing interceptor.
 */
class SubsonicHomeProbe @Inject constructor() : HomeProbe {

    private val client = HttpClientFactory.okHttpClient.newBuilder()
        .callTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
        // A redirect leads somewhere else, which is not the server being asked about.
        .followRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    override suspend fun answers(home: HttpUrl): Boolean = runInterruptible(Dispatchers.IO) {
        val url = home.newBuilder()
            .encodedPath(home.restPath + "ping$VIEW")
            .query("v=1.16.1&c=Wanda&f=json")
            .build()
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                val body = response.peekBody(MAX_ANSWER_BYTES).string()
                "subsonic-response" in HttpClientFactory.jsonConfig.decodeFromString<JsonObject>(body)
            }
        } catch (_: IOException) {
            // Refused, unreachable or too slow all mean the same: it does not answer.
            false
        } catch (_: SerializationException) {
            // Something answered, and it was not a music server.
            false
        }
    }

    private companion object {
        /** Milliseconds on a home network; short enough that waiting for it is not felt as a stall. */
        const val TIMEOUT_MS = 1_500L
        const val MAX_ANSWER_BYTES = 64L * 1024
    }
}
