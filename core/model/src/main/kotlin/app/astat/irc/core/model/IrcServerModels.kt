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
    ZNC,
    BOUNCER_ZNC_SOJU,
    SANDBOX_DEMO,
    CUSTOM,
}

data class ZncCredentials(
    val username: String = "",
    val clientId: String = "astatirc",
    val network: String = "",
    val password: String = "",
) {
    fun formatPass(): String {
        val cleanUser = username.trim()
        val cleanClient = clientId.trim().filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        val cleanNetwork = network.trim()
        if (cleanUser.isEmpty()) return password
        val userPart = buildString {
            append(cleanUser)
            if (cleanClient.isNotEmpty()) {
                append('@')
                append(cleanClient)
            }
            if (cleanNetwork.isNotEmpty()) {
                append('/')
                append(cleanNetwork)
            }
        }
        return "$userPart:$password"
    }

    companion object {
        /** Mirrors ZNC CClient::ParsePass: [user[@identifier][/network]:]password */
        fun parsePass(rawPass: String): ZncCredentials? {
            val colonIdx = rawPass.indexOf(':')
            if (colonIdx <= 0) return null
            val authPrefix = rawPass.substring(0, colonIdx)
            val password = rawPass.substring(colonIdx + 1)
            val slashIdx = authPrefix.lastIndexOf('/')
            val (userAndClient, network) = if (slashIdx > 0) {
                authPrefix.substring(0, slashIdx) to authPrefix.substring(slashIdx + 1)
            } else {
                authPrefix to ""
            }
            val atIdx = userAndClient.lastIndexOf('@')
            val (user, clientId) = if (atIdx > 0) {
                userAndClient.substring(0, atIdx) to userAndClient.substring(atIdx + 1)
            } else {
                userAndClient to ""
            }
            if (user.isBlank()) return null
            return ZncCredentials(
                username = user,
                clientId = clientId,
                network = network,
                password = password,
            )
        }
    }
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
