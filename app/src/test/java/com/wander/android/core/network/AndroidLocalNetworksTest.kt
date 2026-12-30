package com.wander.android.core.network

import android.app.Application
import android.net.ConnectivityManager
import android.net.LinkAddress
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.RouteInfo
import androidx.core.content.getSystemService
import java.net.InetAddress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter.from

/** Which of the phone's networks can be the home one, read through Android's own classes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AndroidLocalNetworksTest {
    private val app = RuntimeEnvironment.getApplication()
    private val manager = app.getSystemService<ConnectivityManager>()!!
    private val networks = AndroidLocalNetworks(app)

    /** Puts the phone on a network with [transports]. It never validates: no internet is needed. */
    private fun connect(vararg transports: Int, vpn: Boolean = false) {
        val capabilities = ShadowNetworkCapabilities.newInstance()
        transports.forEach { shadowOf(capabilities).addTransportType(it) }
        if (vpn) {
            shadowOf(capabilities).removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        } else {
            shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        }
        val properties = LinkProperties().apply {
            call("addLinkAddress", from(LinkAddress::class.java, address("192.168.1.37/24")))
            listOf("192.168.1.1", "fe80::1").forEach { gateway ->
                call("addRoute", from(RouteInfo::class.java, defaultRoute(gateway)))
            }
            setDnsServers(listOf(InetAddress.getByName("192.168.1.1")))
        }
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities)
        shadowOf(manager).setLinkProperties(manager.activeNetwork, properties)
    }

    private fun LinkProperties.call(name: String, argument: ReflectionHelpers.ClassParameter<*>) {
        ReflectionHelpers.callInstanceMethod<Any?>(this, name, argument)
    }

    private fun address(text: String): LinkAddress =
        ReflectionHelpers.callConstructor(LinkAddress::class.java, from(String::class.java, text))

    private fun defaultRoute(gateway: String): RouteInfo = ReflectionHelpers.callConstructor(
        RouteInfo::class.java,
        from(InetAddress::class.java, InetAddress.getByName(gateway))
    )

    @Test
    fun wifiAndEthernetAreLocal() = runBlocking {
        listOf(NetworkCapabilities.TRANSPORT_WIFI, NetworkCapabilities.TRANSPORT_ETHERNET).forEach { transport ->
            connect(transport)
            val network = networks.current()!!
            assertEquals("192.168.1.0/24", network.identity.subnet)
            assertEquals("192.168.1.1", network.identity.gateway)
            assertTrue(network.identity.routers.single().startsWith("fe80:"))
            assertEquals(network, networks.changes.first())
        }
    }

    @Test
    fun mobileDataAndVpnsAreNot() {
        connect(NetworkCapabilities.TRANSPORT_CELLULAR)
        assertNull(networks.current())

        connect(NetworkCapabilities.TRANSPORT_WIFI, NetworkCapabilities.TRANSPORT_VPN, vpn = true)
        assertNull(networks.current())
    }
}
