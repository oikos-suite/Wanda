package com.wander.android.data.sources.navidrome.home

import com.wander.android.R
import com.wander.android.core.network.CleartextPolicy
import com.wander.android.core.network.NetworkIdentity
import com.wander.android.core.network.UserFacingException
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * The second address of the Navidrome server, for when the phone is at home.
 *
 * [main] stays the server's identity: every stored URL, cache key and share is made from it, and
 * [toHome] swaps the address on a request as it leaves. [network] is the one [home] answered on
 * when it was saved, and the only one it is used on; null until that has happened.
 */
data class HomeAddress(val main: HttpUrl, val home: HttpUrl, val network: NetworkIdentity?) {

    /** [url] at the home address, or null when it is not a request home should answer. */
    fun toHome(url: HttpUrl): HttpUrl? {
        val sameOrigin = url.scheme == main.scheme && url.host == main.host && url.port == main.port
        val endpoint = url.encodedPath.removePrefix(main.restPath)
        val answeredAtHome = sameOrigin && url.encodedPath.startsWith(main.restPath) &&
            endpoint.removeSuffix(VIEW) !in LINK_ENDPOINTS
        if (!answeredAtHome) return null
        return url.newBuilder()
            .scheme(home.scheme)
            .host(home.host)
            .port(home.port)
            .encodedPath(home.restPath + endpoint)
            .build()
    }

    companion object {
        /**
         * Navidrome writes these links from the address it was asked at. Asked at home, it would
         * hand out a link to a private address, dead for whoever receives it.
         */
        private val LINK_ENDPOINTS = setOf("createShare", "getShares")

        /**
         * What was typed for the server at [main], as an address to use, or why it cannot be one.
         *
         * An address with no scheme gets `http://` only where the app allows plain HTTP at all:
         * a private address has no certificate to offer, and anything else is assumed HTTPS.
         */
        fun parse(typed: String, main: String): Result<HttpUrl> {
            val text = typed.trim()
            val url = (if ("://" in text) text else "${schemeFor(text)}://$text").toHttpUrlOrNull()
                ?: return invalid(R.string.home_address_invalid)
            val bare = url.username.isEmpty() && url.password.isEmpty() && url.query == null && url.fragment == null
            return when {
                !bare -> invalid(R.string.home_address_invalid)
                !url.isHttps && !CleartextPolicy.allows(url.host) -> invalid(R.string.home_address_needs_https)
                url.restBase() == main.toHttpUrlOrNull()?.restBase() -> invalid(R.string.home_address_is_main)
                else -> Result.success(url)
            }
        }

        private fun schemeFor(text: String): String {
            val host = "https://$text".toHttpUrlOrNull()?.host
            return if (host != null && CleartextPolicy.allows(host)) "http" else "https"
        }

        private fun invalid(reason: Int) =
            Result.failure<HttpUrl>(UserFacingException(reason, "Home address rejected"))
    }
}

/** The path every Subsonic endpoint of the server at this address starts with. */
internal val HttpUrl.restPath: String get() = encodedPath.trimEnd('/') + "/rest/"

private fun HttpUrl.restBase(): HttpUrl = newBuilder().encodedPath(restPath).build()

internal const val VIEW = ".view"
