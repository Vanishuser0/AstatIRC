package app.astat.irc.core.data.repository

import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.ChannelDirectoryEntry
import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.MentionItem
import app.astat.irc.core.model.ServerStateSummary
import app.astat.irc.core.model.TypingUser
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

interface AstatRepository {
    fun observeServers(): Flow<ImmutableList<ServerStateSummary>>
    fun observeServerLogs(serverId: String): Flow<ImmutableList<String>>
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
    suspend fun reorderServers(orderedServerIds: List<String>)
    suspend fun moveServer(serverId: String, direction: Int)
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
