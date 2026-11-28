package app.relay.irc.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.relay.irc.core.data.repository.RelayRepository
import app.relay.irc.core.model.ChannelDirectoryEntry
import app.relay.irc.core.model.ChannelSummary
import app.relay.irc.core.model.IrcServerConfig
import app.relay.irc.core.model.MentionItem
import app.relay.irc.core.model.SaslMechanism
import app.relay.irc.core.model.ServerStateSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class HomeUiState(
    val servers: ImmutableList<ServerStateSummary> = persistentListOf(),
    val selectedServerId: String? = null,
    val searchQuery: String = "",
    val channels: ImmutableList<ChannelSummary> = persistentListOf(),
    val mentions: ImmutableList<MentionItem> = persistentListOf(),
    val directory: ImmutableList<ChannelDirectoryEntry> = persistentListOf(),
    val unreadMentionCount: Int = 0,
    val defaultNickname: String = "RelayUser",
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: RelayRepository,
) : ViewModel() {

    private val selectedServerId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeServers(),
        repository.observeChannels(),
        repository.observeMentions(),
        repository.observeChannelDirectory(),
        selectedServerId,
        searchQuery,
        repository.observePreferences(),
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val servers = args[0] as ImmutableList<ServerStateSummary>
        @Suppress("UNCHECKED_CAST")
        val allChannels = args[1] as ImmutableList<ChannelSummary>
        @Suppress("UNCHECKED_CAST")
        val allMentions = args[2] as ImmutableList<MentionItem>
        @Suppress("UNCHECKED_CAST")
        val allDirectory = args[3] as ImmutableList<ChannelDirectoryEntry>
        val serverFilter = args[4] as String?
        val query = (args[5] as String).trim()
        val prefs = args[6] as app.relay.irc.core.model.AppPreferences

        val filteredChannels = allChannels.filter { ch ->
            (serverFilter == null || ch.serverId == serverFilter) &&
                (query.isEmpty() || ch.target.contains(query, ignoreCase = true) ||
                    ch.lastMessagePreview.contains(query, ignoreCase = true))
        }.toImmutableList()

        val filteredMentions = allMentions.filter { m ->
            (serverFilter == null || m.serverId == serverFilter) &&
                (query.isEmpty() || m.excerpt.contains(query, ignoreCase = true) ||
                    m.senderNick.contains(query, ignoreCase = true))
        }.toImmutableList()

        val filteredDirectory = allDirectory.filter { entry ->
            (serverFilter == null || entry.serverId == serverFilter) &&
                (query.isEmpty() || entry.channelName.contains(query, ignoreCase = true) ||
                    entry.topic.contains(query, ignoreCase = true))
        }.toImmutableList()

        HomeUiState(
            servers = servers,
            selectedServerId = serverFilter,
            searchQuery = query,
            channels = filteredChannels,
            mentions = filteredMentions,
            directory = filteredDirectory,
            unreadMentionCount = allChannels.sumOf { it.mentionCount },
            defaultNickname = prefs.defaultNickname,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(),
    )

    fun selectServer(serverId: String?) {
        selectedServerId.value = serverId
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun joinChannel(serverId: String, channelName: String) {
        viewModelScope.launch {
            repository.joinChannel(serverId, channelName)
        }
    }

    fun refreshDirectory() {
        viewModelScope.launch {
            repository.refreshChannelDirectory(selectedServerId.value)
        }
    }

    fun addServer(
        name: String,
        host: String,
        port: Int,
        useTls: Boolean,
        nickname: String,
        channelsCsv: String,
        saslMechanism: SaslMechanism,
        saslUsername: String,
        saslPassword: String,
        isSandboxDemo: Boolean,
        keepAliveForeground: Boolean,
    ) {
        viewModelScope.launch {
            val channels = channelsCsv.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { if (it.startsWith("#") || it.startsWith("&")) it else "#$it" }
                .toImmutableList()
            val config = IrcServerConfig(
                id = UUID.randomUUID().toString(),
                name = name.ifBlank { host },
                host = host.trim(),
                port = port,
                useTls = useTls,
                nickname = nickname.ifBlank { "RelayUser" },
                username = nickname.ifBlank { "relay" }.lowercase(),
                realname = "Relay IRC Client",
                saslMechanism = saslMechanism,
                saslUsername = saslUsername.trim(),
                saslPassword = saslPassword,
                autoJoinChannels = channels,
                isSandboxDemo = isSandboxDemo,
                keepAliveForeground = keepAliveForeground,
                createdAtEpochMs = System.currentTimeMillis(),
            )
            repository.addAndConnectServer(config)
        }
    }
}
