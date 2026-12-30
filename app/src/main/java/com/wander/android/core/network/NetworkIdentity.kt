package com.wander.android.core.network

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import kotlinx.serialization.Serializable

/**
 * What a local network looks like from this phone, to tell somebody's home from another network
 * that happens to use the same addresses.
 *
 * Read from what the router hands out, which needs no permission; the Wi-Fi's name would need the
 * location one. An IPv4 subnet and gateway are weak evidence, since half the world's homes are
 * `192.168.1.0/24` behind `192.168.1.1`. The DNS servers and the search domain narrow it down, and
 * [routers], the router's own link-local IPv6 addresses, all but settle it: they are made from its
 * hardware address or at random, so two networks do not share one by accident.
 *
 * It is recognition, not proof: a network built to imitate this one, by somebody who knows all of
 * it, matches.
 */
@Serializable
data class NetworkIdentity(
    val subnet: String,
    val gateway: String,
    val dns: Set<String>,
    val domain: String,
    val routers: Set<String>
) {
    /**
     * Whether [other] is this same network. One router in common is enough, since a network can
     * have several and they come and go; a network with IPv6 routers is never one without.
     */
    fun matches(other: NetworkIdentity): Boolean =
        subnet == other.subnet && gateway == other.gateway && dns == other.dns && domain == other.domain &&
            (if (routers.isEmpty()) other.routers.isEmpty() else routers.any { it in other.routers })

    companion object {
        /** Null for a network with no IPv4 address or gateway: too little to recognise it by. */
        fun of(
            addresses: List<Pair<InetAddress, Int>>,
            defaultGateways: List<InetAddress>,
            dnsServers: List<InetAddress>,
            domain: String?
        ): NetworkIdentity? {
            val own = addresses.firstOrNull { (it, _) -> it is Inet4Address && !it.isLinkLocalAddress }
            val gateway = defaultGateways.firstOrNull { it is Inet4Address && !it.isAnyLocalAddress }
            if (own == null || gateway == null) return null
            val (address, prefix) = own
            return NetworkIdentity(
                subnet = "${masked(address.address, prefix)}/$prefix",
                gateway = gateway.hostAddress.orEmpty(),
                // IPv4 only: an IPv6 one can sit in the prefix the provider hands out, which moves.
                dns = dnsServers.filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress }.toSet(),
                domain = domain.orEmpty(),
                // Without the "%wlan0" that names this phone's interface rather than the router.
                routers = defaultGateways.filter { it is Inet6Address && it.isLinkLocalAddress }
                    .mapNotNull { it.hostAddress?.substringBefore('%') }.toSet()
            )
        }

        private fun masked(address: ByteArray, prefix: Int): String =
            address.mapIndexed { index, byte ->
                val bits = (prefix - index * Byte.SIZE_BITS).coerceIn(0, Byte.SIZE_BITS)
                byte.toInt() and (BYTE_MASK shl (Byte.SIZE_BITS - bits)) and BYTE_MASK
            }.joinToString(".")

        private const val BYTE_MASK = 0xFF
    }
}
