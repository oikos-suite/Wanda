package com.wander.android.data.sources.navidrome.home

import com.wander.android.core.network.LocalNetwork
import com.wander.android.core.network.LocalNetworks
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/**
 * Sends the Navidrome server's requests to its home address while that is in use, and to the main
 * one otherwise. On every client that reaches the server: API calls, streams, downloads and covers.
 */
@Singleton
class HomeAddressRouting @Inject constructor(
    private val chooser: HomeAddressChooser,
    private val networks: LocalNetworks
) {
    /** Goes after the request signer, which only knows the server by its main address. */
    fun install(builder: OkHttpClient.Builder): OkHttpClient.Builder =
        builder.addInterceptor(::reroute).addNetworkInterceptor(::guard)

    private fun reroute(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val route = routeFor(request)
        return route?.let { askAtHome(chain, request, it) } ?: chain.proceed(request)
    }

    /** What the home address answered, or null when it failed and the main one is to be asked. */
    private fun askAtHome(chain: Interceptor.Chain, request: Request, route: HomeRoute): Response? {
        val attempt = HomeAttempt(route.network)
        val atHome = request.newBuilder().url(route.url).tag(HomeAttempt::class, attempt).build()
        val response = try {
            chain.withConnectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS).proceed(atHome)
        } catch (e: IOException) {
            if (chain.call().isCanceled()) throw e
            chooser.reportFailure(route)
            // Once it has gone out, nobody knows whether a write was carried out.
            if (attempt.sent && !request.isRead()) throw e
            return null
        }
        val isDown = response.code in GATEWAY_ERRORS && request.isRead()
        if (isDown) {
            response.close()
            chooser.reportFailure(route)
        }
        // Answered as the request that was made. The URL that was fetched is signed, and Media3
        // writes the URL it was "redirected" to into its cache's index.
        return if (isDown) null else response.newBuilder().request(request).build()
    }

    /** Called with a connection open and nothing sent on it: the last moment to hold the token back. */
    private fun guard(chain: Interceptor.Chain): Response {
        val attempt = chain.request().tag(HomeAttempt::class) ?: return chain.proceed(chain.request())
        if (networks.current() != attempt.network) throw IOException("The phone left its home network")
        attempt.sent = true
        return chain.proceed(chain.request())
    }

    private fun routeFor(request: Request): HomeRoute? = try {
        runBlocking { chooser.route(request.url) }
    } catch (_: InterruptedException) {
        // The player interrupts the thread of a load it no longer wants.
        Thread.currentThread().interrupt()
        throw InterruptedIOException("Interrupted while choosing the server's address")
    }

    private class HomeAttempt(val network: LocalNetwork) {
        @Volatile
        var sent = false
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 1_500

        /** A proxy at home whose server is down. */
        val GATEWAY_ERRORS = 502..504
    }
}

/**
 * Whether asking twice does no harm. Subsonic sends its writes as GETs too, so it is the endpoint
 * that says so, and one not known to be a read counts as a write.
 */
private fun Request.isRead(): Boolean {
    val endpoint = url.pathSegments.last().removeSuffix(VIEW)
    return method == "GET" && (endpoint.startsWith("get") || endpoint.startsWith("search") || endpoint in READS)
}

private val READS = setOf("ping", "stream", "download")
