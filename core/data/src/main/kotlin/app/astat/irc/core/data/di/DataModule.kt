package app.astat.irc.core.data.di

import app.astat.irc.core.data.net.DohDnsResolver
import app.astat.irc.core.data.repository.AstatRepository
import app.astat.irc.core.data.repository.AstatRepositoryImpl
import app.astat.irc.core.data.service.AndroidKeyChainClientCertificateProvider
import app.astat.irc.core.data.service.NoOpPushEndpointProvider
import app.astat.irc.core.data.service.PushEndpointProvider
import app.astat.irc.core.irc.net.HostAddressResolver
import app.astat.irc.core.irc.session.ClientCertificateProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindAstatRepository(impl: AstatRepositoryImpl): AstatRepository

    @Binds
    @Singleton
    abstract fun bindPushEndpointProvider(impl: NoOpPushEndpointProvider): PushEndpointProvider

    @Binds
    @Singleton
    abstract fun bindClientCertificateProvider(
        impl: AndroidKeyChainClientCertificateProvider,
    ): ClientCertificateProvider

    @Binds
    @Singleton
    abstract fun bindHostAddressResolver(
        impl: DohDnsResolver,
    ): HostAddressResolver
}
