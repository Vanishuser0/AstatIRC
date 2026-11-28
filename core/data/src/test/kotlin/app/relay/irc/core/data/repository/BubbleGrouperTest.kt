package app.relay.irc.core.data.repository

import app.relay.irc.core.database.entity.MessageEntity
import app.relay.irc.core.database.entity.ReactionEntity
import app.relay.irc.core.model.BubbleGroupPosition
import app.relay.irc.core.model.MessageKind
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BubbleGrouperTest {

    @Test
    fun `groups consecutive messages from same sender within 3 minutes`() {
        val t0 = 1_700_000_000_000L
        val messages = listOf(
            msg("m1", "Elena", t0),
            msg("m2", "Elena", t0 + 30_000L),
            msg("m3", "Elena", t0 + 60_000L),
            msg("m4", "Elena", t0 + 400_000L), // Beyond 3-minute gap
            msg("m5", "Linus", t0 + 410_000L),
        )
        val reactions = listOf(
            ReactionEntity("r1", "s1", "#test", "m1", "👍", "RelayUser"),
            ReactionEntity("r2", "s1", "#test", "m1", "👍", "Linus"),
        )

        val result = BubbleGrouper.buildMessages(messages, reactions, "RelayUser")

        assertThat(result.map { it.groupPosition }).containsExactly(
            BubbleGroupPosition.TOP,
            BubbleGroupPosition.MIDDLE,
            BubbleGroupPosition.BOTTOM,
            BubbleGroupPosition.SINGLE,
            BubbleGroupPosition.SINGLE,
        ).inOrder()

        assertThat(result[0].reactions).hasSize(1)
        assertThat(result[0].reactions[0].count).isEqualTo(2)
        assertThat(result[0].reactions[0].reactedByMe).isTrue()
    }

    private fun msg(id: String, nick: String, ts: Long) = MessageEntity(
        id = id,
        serverId = "s1",
        targetNormalized = "#test",
        targetDisplay = "#test",
        msgId = id,
        senderNick = nick,
        timestampEpochMs = ts,
        rawContent = "hello $id",
        replyToMsgId = null,
        replyToNick = null,
        replyToExcerpt = null,
        kind = MessageKind.CHAT.name,
        isMine = false,
        isMention = false,
        rawIrcLine = null,
    )
}
