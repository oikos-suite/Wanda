package com.wander.android.di

import android.os.SystemClock
import com.wander.android.core.network.AndroidLocalNetworks
import com.wander.android.core.network.LocalNetworks
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.sources.navidrome.home.HomeAddressChooser
import com.wander.android.data.sources.navidrome.home.HomeProbe
import com.wander.android.data.sources.navidrome.home.SubsonicHomeProbe
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
object HomeAddressModule {

    @Provides
    fun provideLocalNetworks(networks: AndroidLocalNetworks): LocalNetworks = networks

    @Provides
    @Singleton
    fun provideHomeProbe(probe: SubsonicHomeProbe): HomeProbe = probe

    @Provides
    @Singleton
    fun provideHomeAddressChooser(
        secureStorage: SecureStorage,
        networks: LocalNetworks,
        probe: HomeProbe
    ): HomeAddressChooser = HomeAddressChooser(
        stored = secureStorage.homeAddress.address,
        networks = networks,
        probe = probe,
        scope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
        clock = SystemClock::elapsedRealtime
    )
}
