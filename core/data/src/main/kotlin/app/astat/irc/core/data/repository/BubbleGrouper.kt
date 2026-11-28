package app.astat.irc.core.data.repository

import app.astat.irc.core.database.entity.MessageEntity
import app.astat.irc.core.database.entity.ReactionEntity
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.model.BubbleGroupPosition
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.ReactionCount
import app.astat.irc.core.model.ReplyPreview
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

object BubbleGrouper {

    private const val GROUP_WINDOW_MS = 180_000L

    fun buildMessages(
        entities: List<MessageEntity>,
        reactions: List<ReactionEntity>,
        myNickname: String,
    ): ImmutableList<ChatMessage> {
        if (entities.isEmpty()) return emptyList<ChatMessage>().toImmutableList()

        val reactionsByMsg = reactions.groupBy { it.targetMsgId }

        return entities.mapIndexed { index, entity ->
            val kind = runCatching { MessageKind.valueOf(entity.kind) }.getOrDefault(MessageKind.CHAT)
            val prev = entities.getOrNull(index - 1)
            val next = entities.getOrNull(index + 1)

            val sameAsPrev = prev != null && canGroup(prev, entity, kind)
            val sameAsNext = next != null && canGroup(entity, next, kind)

            val position = when {
                sameAsPrev && sameAsNext -> BubbleGroupPosition.MIDDLE
                !sameAsPrev && sameAsNext -> BubbleGroupPosition.TOP
                sameAsPrev && !sameAsNext -> BubbleGroupPosition.BOTTOM
                else -> BubbleGroupPosition.SINGLE
            }

            val parsed = IrcTextFormatter.format(entity.rawContent)
            val msgReactions = reactionsByMsg[entity.msgId]
                .orEmpty()
                .groupBy { it.emoji }
                .map { (emoji, list) ->
                    ReactionCount(
                        emoji = emoji,
                        count = list.size,
                        reactedByMe = list.any { it.senderNick.equals(myNickname, ignoreCase = true) },
                    )
                }
                .sortedByDescending { it.count }
                .toImmutableList()

            val replyPreview = if (!entity.replyToMsgId.isNullOrBlank()) {
                ReplyPreview(
                    messageId = entity.replyToMsgId!!,
                    senderNick = entity.replyToNick.orEmpty(),
                    excerpt = entity.replyToExcerpt.orEmpty(),
                )
            } else {
                null
            }

            ChatMessage(
                id = entity.id,
                serverId = entity.serverId,
                target = entity.targetDisplay,
                msgId = entity.msgId,
                senderNick = entity.senderNick,
                senderColorSeed = IrcTextFormatter.nickColorSeed(entity.senderNick),
                timestampEpochMs = entity.timestampEpochMs,
                rawContent = entity.rawContent,
                formattedSpans = parsed.spans,
                mediaAttachments = parsed.mediaAttachments,
                replyTo = replyPreview,
                reactions = msgReactions,
                kind = kind,
                isMine = entity.isMine,
                isMention = entity.isMention,
                groupPosition = position,
                rawIrcLine = entity.rawIrcLine,
            )
        }.toImmutableList()
    }

    private fun canGroup(
        earlier: MessageEntity,
        later: MessageEntity,
        currentKind: MessageKind,
    ): Boolean {
        if (currentKind != MessageKind.CHAT) return false
        if (earlier.kind != MessageKind.CHAT.name || later.kind != MessageKind.CHAT.name) return false
        if (!earlier.senderNick.equals(later.senderNick, ignoreCase = true)) return false
        if (earlier.isMine != later.isMine) return false
        return (later.timestampEpochMs - earlier.timestampEpochMs) in 0L..GROUP_WINDOW_MS
    }
}
