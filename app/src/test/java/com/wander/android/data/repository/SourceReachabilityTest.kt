package com.wander.android.data.repository

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import com.wander.android.core.network.ConnectivityObserver
import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.SourceType
import com.wander.android.data.sources.navidrome.home.AtHome
import com.wander.android.data.sources.navidrome.home.FakeLocalNetworks
import com.wander.android.data.sources.navidrome.home.HomeAddressChooser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

/** On a Wi-Fi whose internet is down, with a server whose main address is out on the internet. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SourceReachabilityTest {
    private val app = RuntimeEnvironment.getApplication()
    private val networks = FakeLocalNetworks(AtHome)
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val storage = SecureStorage(FakeSharedPreferences()).apply {
        setNavidromeCredentials("https://music.example.com", "alice", "secret")
        homeAddress.set("http://192.168.1.5:4533".toHttpUrl(), AtHome.identity)
    }

    init {
        val manager = app.getSystemService<ConnectivityManager>()!!
        val wifi = ShadowNetworkCapabilities.newInstance()
        shadowOf(wifi).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, wifi)
    }

    private val chooser = HomeAddressChooser(storage.homeAddress.address, networks, { true }, scope) { 0L }
    private val reachability = SourceReachability(ConnectivityObserver(app), storage, chooser)

    @Test
    fun theServerIsReachableWhileItsHomeAddressAnswers() {
        assertTrue(reachability.isReachable(SourceType.NAVIDROME))
        assertFalse(reachability.isReachable(SourceType.YTMUSIC))

        networks.move(null)
        assertFalse(reachability.isReachable(SourceType.NAVIDROME))
        scope.cancel()
    }

    @Test
    fun offlineModeStillMeansOffline() {
        storage.setOfflineMode(true)
        assertFalse(reachability.isReachable(SourceType.NAVIDROME))
        scope.cancel()
    }
}
