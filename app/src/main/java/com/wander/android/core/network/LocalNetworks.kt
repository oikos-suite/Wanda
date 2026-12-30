package com.wander.android.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/**
 * The Wi-Fi or wired network the phone is on. [handle] is Android's number for this one connection
 * to it: leaving and coming back gives a new one.
 */
data class LocalNetwork(val handle: Long, val identity: NetworkIdentity)

/** Which local network the phone is using, if any. */
interface LocalNetworks {
    /**
     * The network in use, then each one that replaces it; null on mobile data, behind a VPN, or
     * cut off. A callback rather than a poll, registered only while somebody collects this.
     */
    val changes: Flow<LocalNetwork?>

    /** The network in use at this instant, asked of Android rather than remembered. */
    fun current(): LocalNetwork?
}

@Singleton
class AndroidLocalNetworks @Inject constructor(
    @ApplicationContext context: Context
) : LocalNetworks {
    private val manager = context.getSystemService<ConnectivityManager>()

    override val changes: Flow<LocalNetwork?> = manager?.let(::observe) ?: flowOf(null)

    override fun current(): LocalNetwork? = manager?.run {
        activeNetwork?.let { localNetwork(it, getNetworkCapabilities(it), getLinkProperties(it)) }
    }

    private fun observe(cm: ConnectivityManager): Flow<LocalNetwork?> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            // Each arrives on its own, on one thread; Android asks not to query it back from here.
            private var capabilities: NetworkCapabilities? = null
            private var properties: LinkProperties? = null

            override fun onAvailable(network: Network) {
                capabilities = null
                properties = null
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                capabilities = networkCapabilities
                trySend(localNetwork(network, capabilities, properties))
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                properties = linkProperties
                trySend(localNetwork(network, capabilities, properties))
            }

            override fun onLost(network: Network) {
                trySend(null)
            }
        }
        // With no network at all the callback stays silent, so the answer now is sent first.
        trySend(current())
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}

private fun localNetwork(
    network: Network,
    capabilities: NetworkCapabilities?,
    properties: LinkProperties?
): LocalNetwork? {
    if (capabilities == null || properties == null || !capabilities.isLocal()) return null
    val identity = NetworkIdentity.of(
        addresses = properties.linkAddresses.map { it.address to it.prefixLength },
        defaultGateways = properties.routes.filter { it.isDefaultRoute }.mapNotNull<_, InetAddress> { it.gateway },
        dnsServers = properties.dnsServers,
        domain = properties.domains
    )
    return identity?.let { LocalNetwork(network.networkHandle, it) }
}

/** A VPN carries the Wi-Fi's transport too, but describes its own tunnel, which is the same anywhere. */
private fun NetworkCapabilities.isLocal(): Boolean =
    hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN) &&
        !hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
        (hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
