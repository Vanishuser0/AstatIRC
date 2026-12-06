package app.astat.irc.core.irc.session

import app.astat.irc.core.irc.protocol.MemberModeChange
import app.astat.irc.core.model.ChannelDirectoryEntry
import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.ConnectionState
import app.astat.irc.core.model.IrcServerConfig
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface IrcEvent {
    val serverId: String

    data class ConnectionStateChanged(
        override val serverId: String,
        val state: ConnectionState,
    ) : IrcEvent

    data class LogLine(
        override val serverId: String,
        val line: String,
    ) : IrcEvent

    data class SelfJoinedChannel(
        override val serverId: String,
        val target: String,
    ) : IrcEvent

    data class SelfPartedChannel(
        override val serverId: String,
        val target: String,
    ) : IrcEvent

    data class SelfNickChanged(
        override val serverId: String,
        val newNick: String,
    ) : IrcEvent

    data class MessageReceived(
        override val serverId: String,
        val message: ChatMessage,
    ) : IrcEvent

    data class HistoryBatchReceived(
        override val serverId: String,
        val target: String,
        val messages: List<ChatMessage>,
    ) : IrcEvent

    data class ReactionUpdated(
        override val serverId: String,
        val target: String,
        val targetMsgId: String,
        val emoji: String,
        val senderNick: String,
        val removed: Boolean,
    ) : IrcEvent

    data class TopicChanged(
        override val serverId: String,
        val target: String,
        val topic: String,
    ) : IrcEvent

    data class MembersSnapshot(
        override val serverId: String,
        val target: String,
        val members: List<ChannelMember>,
    ) : IrcEvent

    data class MemberJoined(
        override val serverId: String,
        val target: String,
        val member: ChannelMember,
    ) : IrcEvent

    data class MemberParted(
        override val serverId: String,
        val target: String,
        val nick: String,
    ) : IrcEvent

    data class UserQuit(
        override val serverId: String,
        val nick: String,
        val reason: String,
    ) : IrcEvent

    data class UserNickChanged(
        override val serverId: String,
        val oldNick: String,
        val newNick: String,
    ) : IrcEvent

    data class MemberAwayChanged(
        override val serverId: String,
        val nick: String,
        val isAway: Boolean,
    ) : IrcEvent

    data class MemberAccountChanged(
        override val serverId: String,
        val nick: String,
        val accountName: String?,
    ) : IrcEvent

    data class WhoisResultReceived(
        override val serverId: String,
        val nick: String,
        val summary: String,
    ) : IrcEvent

    data class TypingChanged(
        override val serverId: String,
        val target: String,
        val nick: String,
        val active: Boolean,
    ) : IrcEvent

    data class ChannelDirectoryUpdated(
        override val serverId: String,
        val entries: List<ChannelDirectoryEntry>,
    ) : IrcEvent

    data class ChannelModeStateUpdated(
        override val serverId: String,
        val target: String,
        val activeModes: String,
        val isTopicProtected: Boolean,
    ) : IrcEvent

    data class MemberModesChanged(
        override val serverId: String,
        val target: String,
        val changes: List<MemberModeChange>,
    ) : IrcEvent
}

interface IrcSession {
    val config: IrcServerConfig
    val connectionState: StateFlow<ConnectionState>
    val events: SharedFlow<IrcEvent>

    suspend fun connect()
    suspend fun disconnect()
    suspend fun joinChannel(channel: String, key: String? = null)
    suspend fun partChannel(channel: String, reason: String? = null)
    suspend fun sendMessage(
        target: String,
        text: String,
        replyToMsgId: String? = null,
    )
    suspend fun sendAction(target: String, actionText: String)
    suspend fun sendNotice(target: String, text: String)
    suspend fun sendReaction(
        target: String,
        targetMsgId: String,
        emoji: String,
        remove: Boolean = false,
    )
    suspend fun sendTyping(target: String, active: Boolean)
    suspend fun changeNick(newNick: String)
    suspend fun requestWhois(nick: String)
    suspend fun setTopic(channel: String, topic: String?)
    suspend fun kickUser(channel: String, nick: String, reason: String? = null)
    suspend fun setAway(reason: String?)
    suspend fun sendRawLine(raw: String)
    suspend fun markRead(target: String, timestampIso: String?)
    suspend fun requestChatHistory(target: String, afterIsoTimestamp: String? = null, limit: Int = 80)
    suspend fun requestChatHistoryBefore(target: String, beforeIsoTimestamp: String, limit: Int = 60)
    suspend fun requestZncPlayback(target: String, fromEpochMs: Long? = null, toEpochMs: Long? = null) = Unit
    suspend fun requestChannelList()
}
