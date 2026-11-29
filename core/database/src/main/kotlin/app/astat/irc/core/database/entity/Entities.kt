package app.astat.irc.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey val id: String,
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
    val saslMechanism: String,
    val saslUsername: String,
    val saslPassword: String,
    val autoJoinChannelsJson: String,
    val isSandboxDemo: Boolean,
    val keepAliveForeground: Boolean,
    val createdAtEpochMs: Long,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "channels",
    indices = [
        Index(value = ["serverId", "targetNormalized"], unique = true),
    ],
)
data class ChannelEntity(
    @PrimaryKey val id: String,
    val serverId: String,
    val serverName: String,
    val target: String,
    val targetNormalized: String,
    val type: String,
    val topic: String,
    val lastMessagePreview: String,
    val lastSenderNick: String,
    val lastTimestampEpochMs: Long,
    val unreadCount: Int,
    val mentionCount: Int,
    val memberCount: Int,
    val isJoined: Boolean,
)

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["serverId", "targetNormalized", "timestampEpochMs"]),
        Index(value = ["serverId", "msgId"], unique = true),
    ],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val serverId: String,
    val targetNormalized: String,
    val targetDisplay: String,
    val msgId: String,
    val senderNick: String,
    val timestampEpochMs: Long,
    val rawContent: String,
    val replyToMsgId: String?,
    val replyToNick: String?,
    val replyToExcerpt: String?,
    val kind: String,
    val isMine: Boolean,
    val isMention: Boolean,
    val rawIrcLine: String?,
)

@Entity(
    tableName = "reactions",
    indices = [
        Index(value = ["serverId", "targetNormalized", "targetMsgId"]),
    ],
)
data class ReactionEntity(
    @PrimaryKey val id: String,
    val serverId: String,
    val targetNormalized: String,
    val targetMsgId: String,
    val emoji: String,
    val senderNick: String,
)
