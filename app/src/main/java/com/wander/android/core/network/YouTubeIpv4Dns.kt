package com.wander.android.core.network

import java.net.Inet4Address
import java.net.InetAddress
import okhttp3.Dns

/**
 * Resolves YouTube's hosts to IPv4 only, when they have IPv4 addresses at all.
 *
 * A googlevideo stream URL is bound to the address that asked for it: `/player` writes the
 * caller's IP into the URL (`ip=`), and googlevideo answers 403 to a fetch from anywhere else.
 * On a dual-stack phone the `/player` call and the media fetch are separate connections to
 * separate hosts, and each can come out over a different family — the API over IPv6, the media
 * over IPv4, or the reverse. Every such stream is refused from its first byte, and Wanda reports a
 * 403 as "Stream expired". Pinning both ends to IPv4 makes them leave from the same address.
 *
 * A network with no IPv4 route still has its CLAT on Android, so IPv4 addresses stay reachable
 * there. A host that answers with IPv6 only is returned as it is.
 */
object YouTubeIpv4Dns : Dns {

    override fun lookup(hostname: String): List<InetAddress> {
        val all = Dns.SYSTEM.lookup(hostname)
        if (!isYouTubeHost(hostname)) return all
        return all.filterIsInstance<Inet4Address>().ifEmpty { all }
    }

    /** The registrable domain, with the leading dot, so `notgooglevideo.com` is not matched. */
    fun isYouTubeHost(hostname: String): Boolean {
        val name = hostname.lowercase()
        return YOUTUBE_DOMAINS.any { name == it || name.endsWith(".$it") }
    }

    private val YOUTUBE_DOMAINS = listOf("googlevideo.com", "youtube.com")
}
