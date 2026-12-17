package com.wander.android

import com.wander.android.core.network.YouTubeIpv4Dns
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeIpv4DnsTest {

    @Test
    fun `the API and media hosts are YouTube's`() {
        assertTrue(YouTubeIpv4Dns.isYouTubeHost("www.youtube.com"))
        assertTrue(YouTubeIpv4Dns.isYouTubeHost("music.youtube.com"))
        assertTrue(YouTubeIpv4Dns.isYouTubeHost("rr5---sn-qjp5q5-5a.googlevideo.com"))
        assertTrue(YouTubeIpv4Dns.isYouTubeHost("YouTube.com"))
    }

    @Test
    fun `lookalikes and other hosts are left alone`() {
        assertFalse(YouTubeIpv4Dns.isYouTubeHost("notgooglevideo.com"))
        assertFalse(YouTubeIpv4Dns.isYouTubeHost("youtube.com.example.org"))
        assertFalse(YouTubeIpv4Dns.isYouTubeHost("lrclib.net"))
    }
}
