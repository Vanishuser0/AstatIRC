package app.astat.irc.core.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class ChannelType {
    CHANNEL,
    DIRECT_MESSAGE,
}

enum class MessageKind {
    CHAT,
    ACTION,
    NOTICE,
    SYSTEM,
}

enum class BubbleGroupPosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM,
}

enum class MediaTrustLevel {
    TRUSTED_HTTPS,
    UNTRUSTED_EXTERNAL,
}

sealed interface FormattedSpan {
    val text: String

    data class StyledText(
        override val text: String,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strikethrough: Boolean = false,
        val monospace: Boolean = false,
        val fgColorIndex: Int? = null,
        val bgColorIndex: Int? = null,
    ) : FormattedSpan

    data class InlineCode(
        override val text: String,
    ) : FormattedSpan

    data class CodeBlock(
        override val text: String,
        val language: String? = null,
    ) : FormattedSpan

    data class Link(
        override val text: String,
        val url: String,
    ) : FormattedSpan

    data class ChannelLink(
        override val text: String,
        val channelName: String,
    ) : FormattedSpan
}

data class MediaAttachment(
    val url: String,
    val host: String,
    val trustLevel: MediaTrustLevel,
    val isImage: Boolean,
)

data class ReactionCount(
    val emoji: String,
    val count: Int,
    val reactedByMe: Boolean,
)

data class ReplyPreview(
    val messageId: String,
    val senderNick: String,
    val excerpt: String,
)

data class ChatMessage(
    val id: String,
    val serverId: String,
    val target: String,
    val msgId: String,
    val senderNick: String,
    val senderColorSeed: Int,
    val timestampEpochMs: Long,
    val rawContent: String,
    val formattedSpans: ImmutableList<FormattedSpan> = persistentListOf(),
    val mediaAttachments: ImmutableList<MediaAttachment> = persistentListOf(),
    val replyTo: ReplyPreview? = null,
    val reactions: ImmutableList<ReactionCount> = persistentListOf(),
    val kind: MessageKind = MessageKind.CHAT,
    val isMine: Boolean = false,
    val isMention: Boolean = false,
    val groupPosition: BubbleGroupPosition = BubbleGroupPosition.SINGLE,
    val rawIrcLine: String? = null,
)

data class ChannelSummary(
    val id: String,
    val serverId: String,
    val serverName: String,
    val target: String,
    val type: ChannelType,
    val topic: String = "",
    val lastMessagePreview: String = "",
    val lastSenderNick: String = "",
    val lastTimestampEpochMs: Long = 0L,
    val unreadCount: Int = 0,
    val mentionCount: Int = 0,
    val memberCount: Int = 0,
    val isJoined: Boolean = true,
    val activeModes: String = "",
    val isTopicProtected: Boolean? = null,
) {
    companion object {
        fun normalizeChannelName(rawChannel: String): String {
            val token = rawChannel.trim().substringBefore(' ').substringBefore(',').trim()
            if (token.isEmpty() || token == "#" || token == "&") return ""
            return if (token.startsWith("#") || token.startsWith("&")) token else "#$token"
        }

        fun channelId(serverId: String, target: String): String =
            "$serverId::${target.trim().lowercase()}"
    }
}

data class ChannelMember(
    val nick: String,
    val prefixSymbol: String = "",
    val rolePriority: Int = 5,
    val isAway: Boolean = false,
    val accountName: String? = null,
    val prefixSymbols: String = prefixSymbol,
)

data class TypingUser(
    val nick: String,
    val expiresAtEpochMs: Long,
)

data class MentionItem(
    val messageId: String,
    val serverId: String,
    val serverName: String,
    val target: String,
    val senderNick: String,
    val excerpt: String,
    val timestampEpochMs: Long,
    val isDirectMessage: Boolean,
)

data class ChannelDirectoryEntry(
    val serverId: String,
    val serverName: String,
    val channelName: String,
    val memberCount: Int,
    val topic: String,
    val isJoined: Boolean,
)
