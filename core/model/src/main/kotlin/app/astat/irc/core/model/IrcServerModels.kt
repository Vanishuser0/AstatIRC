package app.astat.irc.core.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

enum class SaslMechanism {
    NONE,
    PLAIN,
    SCRAM_SHA_256,
    EXTERNAL,
    NICKSERV,
}

enum class ServerTemplateId {
    LIBERA_CHAT,
    OFTC,
    BOUNCER_ZNC_SOJU,
    SANDBOX_DEMO,
    CUSTOM,
}

data class IrcServerConfig(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val useTls: Boolean,
    val nickname: String,
    val username: String,
    val realname: String,
    val altNickname: String = "",
    val serverPassword: String = "",
    val acceptInvalidCerts: Boolean = false,
    val clientCertAlias: String = "",
    val saslMechanism: SaslMechanism = SaslMechanism.NONE,
    val saslUsername: String = "",
    val saslPassword: String = "",
    val autoJoinChannels: ImmutableList<String> = persistentListOf(),
    val isSandboxDemo: Boolean = false,
    val keepAliveForeground: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val sortOrder: Int = 0,
)

sealed interface ConnectionState {
    data object Disconnected : ConnectionState

    data object Connecting : ConnectionState

    data object Authenticating : ConnectionState

    data object SyncingHistory : ConnectionState

    data class Connected(
        val serverName: String,
        val activeCapabilities: ImmutableSet<String> = persistentSetOf(),
        val latencyMs: Int? = null,
    ) : ConnectionState

    data class Reconnecting(
        val attempt: Int,
        val nextDelayMs: Long,
        val lastError: String? = null,
    ) : ConnectionState

    data class Error(
        val reason: String,
    ) : ConnectionState
}

data class ServerStateSummary(
    val config: IrcServerConfig,
    val connectionState: ConnectionState,
)
