package com.wander.android.data.history

import com.wander.android.R
import com.wander.android.core.network.UserFacingException
import com.wander.android.core.text.uiText
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Reading a ListenBrainz account's listens (`GET /1/user/{name}/listens`), newest first.
 *
 * Listens are public on ListenBrainz, so no token is needed; when the account is connected its
 * token is sent anyway, in the header, which earns a more generous rate limit.
 */
@Singleton
internal class ListenBrainzHistoryApi @Inject constructor(private val http: OkHttpClient) {

    /** Up to [PAGE] listens strictly before [maxTs] (Unix seconds), or the newest when null. */
    suspend fun listens(user: String, maxTs: Long?, token: String?): Result<JsonObject> = withContext(Dispatchers.IO) {
        runCatching {
            val url = API.toHttpUrl().newBuilder()
                .addPathSegments("1/user")
                .addPathSegment(user)
                .addPathSegment("listens")
                .addQueryParameter("count", PAGE.toString())
                .apply { maxTs?.let { addQueryParameter("max_ts", it.toString()) } }
                .build()
            val request = Request.Builder().url(url).get()
                .apply { token?.let { header("Authorization", "Token $it") } }
                .build()
            http.newCall(request).execute().use { response ->
                when {
                    response.code == NOT_FOUND -> throw UserFacingException(
                        uiText(R.string.reason_listenbrainz_no_user, user),
                        "ListenBrainz has no such user"
                    )
                    !response.isSuccessful -> throw IOException("ListenBrainz answered HTTP ${response.code}")
                }
                JSON.parseToJsonElement(response.body.string()) as? JsonObject
                    ?: throw IOException("ListenBrainz sent something that is not a page of listens")
            }
        }
    }

    companion object {
        /** The most ListenBrainz hands out per request. */
        const val PAGE = 1000
        private const val API = "https://api.listenbrainz.org"
        private const val NOT_FOUND = 404
        private val JSON = Json { ignoreUnknownKeys = true }
    }
}
