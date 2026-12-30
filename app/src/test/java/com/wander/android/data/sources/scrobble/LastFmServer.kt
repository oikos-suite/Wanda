package com.wander.android.data.sources.scrobble

import com.wander.android.BuildConfig
import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.SecureStorage
import okhttp3.FormBody
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assume.assumeTrue

/**
 * Last.fm, answering every call with [answer], for a phone signed in with a key of its user's own.
 * What each call asked for is kept in [calls].
 */
internal class LastFmServer(var answer: String = "{}") {
    val calls = mutableListOf<Map<String, String>>()
    val storage = SecureStorage(FakeSharedPreferences())

    init {
        assumeTrue("This build ships its own Last.fm key", BuildConfig.LASTFM_API_KEY.isBlank())
        storage.scrobbling.setLastFmApp("key", "secret")
        storage.scrobbling.connectLastFm("bjork", "session")
    }

    val http: OkHttpClient = OkHttpClient.Builder().addInterceptor(
        Interceptor { chain ->
            val form = chain.request().body as FormBody
            calls += (0 until form.size).associate { form.name(it) to form.value(it) }
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(if ("error" in answer) FORBIDDEN else OK)
                .message("")
                .body(answer.toResponseBody("application/json".toMediaType()))
                .build()
        }
    ).build()

    val client = LastFmClient(http, storage)

    fun refuse(code: Int) {
        answer = """{"error":$code,"message":"refused with $code"}"""
    }

    private companion object {
        const val OK = 200
        const val FORBIDDEN = 403
    }
}
