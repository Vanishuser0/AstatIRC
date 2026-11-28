package app.relay.irc.core.data.di

import app.relay.irc.core.data.repository.RelayRepository
import app.relay.irc.core.data.repository.RelayRepositoryImpl
import app.relay.irc.core.data.service.NoOpPushEndpointProvider
import app.relay.irc.core.data.service.PushEndpointProvider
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
    abstract fun bindRelayRepository(impl: RelayRepositoryImpl): RelayRepository

    @Binds
    @Singleton
    abstract fun bindPushEndpointProvider(impl: NoOpPushEndpointProvider): PushEndpointProvider
}
