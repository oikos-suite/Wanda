package com.wander.android.core.network

import java.net.InetAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkIdentityTest {
    private fun ip(text: String) = InetAddress.getByName(text)

    private fun read(address: String = "192.168.1.37", prefix: Int = 24, gateways: List<String>, dns: List<String>) =
        NetworkIdentity.of(
            addresses = listOf(ip("fe80::abcd") to 64, ip(address) to prefix),
            defaultGateways = gateways.map(::ip),
            dnsServers = dns.map(::ip),
            domain = "lan"
        )

    @Test
    fun describesTheNetworkAndNotThePhone() {
        val gateways = listOf("fe80::1", "192.168.1.1")
        val one = read("192.168.1.37", gateways = gateways, dns = listOf("192.168.1.1", "2001:db8::53"))!!
        val other = read("192.168.1.99", gateways = gateways, dns = listOf("192.168.1.1", "2001:db8:1::53"))!!

        assertEquals("192.168.1.0/24", one.subnet)
        assertEquals(one, other)
        assertTrue(one.matches(other))
    }

    @Test
    fun masksASubnetThatIsNotAWholeByte() {
        assertEquals("172.16.80.0/20", read("172.16.90.7", 20, listOf("172.16.80.1"), listOf("1.1.1.1"))!!.subnet)
    }

    @Test
    fun sameAddressesFromAnotherRouterAreAnotherNetwork() {
        val home = read(gateways = listOf("192.168.1.1", "fe80::1"), dns = listOf("192.168.1.1"))!!

        assertFalse(home.matches(read(gateways = listOf("192.168.1.1", "fe80::2"), dns = listOf("192.168.1.1"))!!))
        assertFalse(home.matches(read(gateways = listOf("192.168.1.1"), dns = listOf("192.168.1.1"))!!))
        assertFalse(home.matches(read(gateways = listOf("192.168.1.254", "fe80::1"), dns = listOf("192.168.1.1"))!!))
        assertFalse(home.matches(read(gateways = listOf("192.168.1.1", "fe80::1"), dns = listOf("8.8.8.8"))!!))
        assertFalse(home.matches(home.copy(domain = "guest")))
    }

    @Test
    fun aNetworkSavedWithoutIpv6IsNotOneThatHasIt() {
        val home = read(gateways = listOf("192.168.1.1"), dns = listOf("192.168.1.1"))!!

        assertTrue(home.matches(home.copy()))
        assertFalse(home.matches(home.copy(routers = setOf("fe80::1"))))
    }

    @Test
    fun aSecondRouterComingOrGoingIsTheSameNetwork() {
        val home = read(gateways = listOf("192.168.1.1", "fe80::1", "fe80::7"), dns = listOf("192.168.1.1"))!!
        assertTrue(home.matches(read(gateways = listOf("192.168.1.1", "fe80::7"), dns = listOf("192.168.1.1"))!!))
    }

    @Test
    fun tooLittleToGoByIsNoIdentity() {
        assertNull(read(gateways = listOf("fe80::1"), dns = emptyList()))
        assertNull(read("169.254.3.4", 16, listOf("192.168.1.1"), emptyList()))
    }
}
