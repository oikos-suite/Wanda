package com.wander.android.data.sources.navidrome.home

import com.wander.android.core.network.LocalNetwork
import com.wander.android.core.network.LocalNetworks
import com.wander.android.core.network.NetworkIdentity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

/** The phone's local network, moved about by the test. */
internal class FakeLocalNetworks(start: LocalNetwork?) : LocalNetworks {
    val announced = MutableStateFlow(start)

    /** What Android answers when asked now, when that is ahead of what it has announced. */
    var actual: LocalNetwork? = start
    var watchers = 0

    override val changes: Flow<LocalNetwork?> = announced.onStart { watchers++ }
    override fun current(): LocalNetwork? = actual

    fun move(network: LocalNetwork?) {
        actual = network
        announced.value = network
    }
}

internal val AtHome = LocalNetwork(
    handle = 1,
    identity = NetworkIdentity("192.168.1.0/24", "192.168.1.1", setOf("192.168.1.1"), "lan", setOf("fe80::1"))
)

/** Somebody else's Wi-Fi, handing out the same addresses from another router. */
internal val AtACafe = LocalNetwork(handle = 2, identity = AtHome.identity.copy(routers = setOf("fe80::2")))
