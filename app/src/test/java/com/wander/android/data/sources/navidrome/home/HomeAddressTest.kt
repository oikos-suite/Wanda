package com.wander.android.data.sources.navidrome.home

import com.wander.android.R
import com.wander.android.core.network.userReason
import com.wander.android.core.text.uiText
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeAddressTest {
    private fun swap(main: String, home: String, url: String) =
        HomeAddress(main.toHttpUrl(), home.toHttpUrl(), null).toHome(url.toHttpUrl())?.toString()

    @Test
    fun swapsSchemeHostAndPortAndKeepsTheQuery() {
        assertEquals(
            "http://192.168.1.5:4533/rest/stream.view?id=a%20b&t=abc&s=def",
            swap(
                "https://music.example.com",
                "http://192.168.1.5:4533",
                "https://music.example.com/rest/stream.view?id=a%20b&t=abc&s=def"
            )
        )
    }

    @Test
    fun swapsTheBasePathEitherWay() {
        assertEquals(
            "http://192.168.1.5:4533/rest/ping.view",
            swap("https://example.com/music", "http://192.168.1.5:4533/", "https://example.com/music/rest/ping.view")
        )
        assertEquals(
            "https://nas.example.org/navidrome/rest/ping.view",
            swap("http://10.0.0.2:4533", "https://nas.example.org/navidrome/", "http://10.0.0.2:4533/rest/ping.view")
        )
    }

    @Test
    fun leavesEverythingButTheServersOwnApiAlone() {
        listOf(
            "https://evil.example.com/music/rest/ping.view",
            "https://example.com:8443/music/rest/ping.view",
            "http://example.com/music/rest/ping.view",
            "https://example.com/agro/rest/ping.view",
            "https://example.com/music/share/abc",
            "https://example.com/musicbox/rest/ping.view"
        ).forEach { assertNull(it, swap("https://example.com/music", "http://192.168.1.5:4533", it)) }
    }

    /** Navidrome builds these links from the address it is asked at: a friend cannot open 192.168.1.5. */
    @Test
    fun shareLinksAreMadeAtTheMainAddress() {
        listOf("createShare.view", "getShares.view", "getShares").forEach {
            assertNull(it, swap("https://example.com", "http://192.168.1.5:4533", "https://example.com/rest/$it"))
        }
    }

    @Test
    fun aBareAddressIsHttpOnlyWhereThatIsAllowed() {
        assertEquals("http://192.168.1.5:4533/", parsed("192.168.1.5:4533"))
        assertEquals("http://nas.local/music", parsed(" nas.local/music "))
        assertEquals("https://home.example.com/", parsed("home.example.com"))
        assertEquals("https://192.168.1.5/", parsed("https://192.168.1.5"))
    }

    @Test
    fun saysWhyAnAddressCannotBeUsed() {
        assertEquals(uiText(R.string.home_address_needs_https), refusal("http://home.example.com"))
        // A tailnet has no exemption from the HTTPS rule.
        assertEquals(uiText(R.string.home_address_needs_https), refusal("http://100.64.0.3:4533"))
        assertEquals(uiText(R.string.home_address_is_main), refusal("music.example.com/"))
        listOf("", "not an address", "ftp://192.168.1.5", "http://me:secret@192.168.1.5", "192.168.1.5/?a=b").forEach {
            assertEquals(it, uiText(R.string.home_address_invalid), refusal(it))
        }
    }

    private fun parsed(typed: String) = HomeAddress.parse(typed, MAIN).getOrThrow().toString()
    private fun refusal(typed: String) = HomeAddress.parse(typed, MAIN).exceptionOrNull()?.userReason()

    private companion object {
        const val MAIN = "https://music.example.com"
    }
}
