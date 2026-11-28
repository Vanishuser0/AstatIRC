package app.astat.irc.core.data.service

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Extension hook for Phase 2 UnifiedPush integration (Soju / ZNC push wakeup).
 */
interface PushEndpointProvider {
    suspend fun currentEndpointUrl(): String?
    suspend fun registerEndpoint(serverId: String)
}

@Singleton
class NoOpPushEndpointProvider @Inject constructor() : PushEndpointProvider {
    override suspend fun currentEndpointUrl(): String? = null
    override suspend fun registerEndpoint(serverId: String) = Unit
}
