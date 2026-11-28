package app.relay.irc.core.data.repository

import app.relay.irc.core.model.AppPreferences
import app.relay.irc.core.model.ChannelDirectoryEntry
import app.relay.irc.core.model.ChannelMember
import app.relay.irc.core.model.ChannelSummary
import app.relay.irc.core.model.ChatMessage
import app.relay.irc.core.model.IrcServerConfig
import app.relay.irc.core.model.MentionItem
import app.relay.irc.core.model.ServerStateSummary
import app.relay.irc.core.model.TypingUser
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

interface RelayRepository {
    fun observeServers(): Flow<ImmutableList<ServerStateSummary>>
    fun observeChannels(): Flow<ImmutableList<ChannelSummary>>
    fun observeChannel(channelId: String): Flow<ChannelSummary?>
    fun observeMessages(channelId: String): Flow<ImmutableList<ChatMessage>>
    fun observeMentions(): Flow<ImmutableList<MentionItem>>
    fun observeChannelMembers(channelId: String): Flow<ImmutableList<ChannelMember>>
    fun observeTypingUsers(channelId: String): Flow<ImmutableList<TypingUser>>
    fun observeChannelDirectory(): Flow<ImmutableList<ChannelDirectoryEntry>>
    fun observePreferences(): Flow<AppPreferences>

    suspend fun ensureInitialized()
    suspend fun updatePreferences(transform: (AppPreferences) -> AppPreferences)
    suspend fun addAndConnectServer(config: IrcServerConfig)
    suspend fun deleteServer(serverId: String)
    suspend fun connectServer(serverId: String)
    suspend fun disconnectServer(serverId: String)
    suspend fun disconnectAll()
    suspend fun joinChannel(serverId: String, channelName: String)
    suspend fun openDirectMessage(serverId: String, targetNick: String): String
    suspend fun markChannelRead(channelId: String)
    suspend fun sendMessage(channelId: String, text: String, replyToMessage: ChatMessage? = null)
    suspend fun toggleReaction(channelId: String, targetMsgId: String, emoji: String)
    suspend fun notifyTyping(channelId: String, active: Boolean)
    suspend fun refreshChannelDirectory(serverId: String? = null)
}
