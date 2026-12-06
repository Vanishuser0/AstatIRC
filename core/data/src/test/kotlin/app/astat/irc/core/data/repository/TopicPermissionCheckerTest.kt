package app.astat.irc.core.data.repository

import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChannelType
import app.astat.irc.core.model.TopicEditBlockReason
import app.astat.irc.core.model.TopicPermissionChecker
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TopicPermissionCheckerTest {

    private fun sampleChannel(
        type: ChannelType = ChannelType.CHANNEL,
        isJoined: Boolean = true,
        isTopicProtected: Boolean? = true,
    ) = ChannelSummary(
        id = "srv::#ircv3",
        serverId = "srv",
        serverName = "Libera",
        target = if (type == ChannelType.CHANNEL) "#ircv3" else "Elena",
        type = type,
        isJoined = isJoined,
        isTopicProtected = isTopicProtected,
    )

    @Test
    fun `blocks topic edits for non-ops when channel has plus-t`() {
        val members = listOf(
            ChannelMember(nick = "Elena", prefixSymbol = "@", rolePriority = 2),
            ChannelMember(nick = "voicedUser", prefixSymbol = "+", rolePriority = 4),
            ChannelMember(nick = "alice", prefixSymbol = "", rolePriority = 5),
        )

        assertThat(
            TopicPermissionChecker.topicEditBlockReason(
                channel = sampleChannel(isTopicProtected = true),
                members = members,
                myNick = "alice",
                isConnected = true,
            ),
        ).isEqualTo(TopicEditBlockReason.TOPIC_LOCKED_NEEDS_OP)

        assertThat(
            TopicPermissionChecker.topicEditBlockReason(
                channel = sampleChannel(isTopicProtected = true),
                members = members,
                myNick = "voicedUser",
                isConnected = true,
            ),
        ).isEqualTo(TopicEditBlockReason.TOPIC_LOCKED_NEEDS_OP)
    }

    @Test
    fun `allows topic edits for op halfop or when minus-t is active`() {
        val members = listOf(
            ChannelMember(nick = "elena", prefixSymbol = "@", rolePriority = 2),
            ChannelMember(nick = "kai", prefixSymbol = "%", rolePriority = 3),
            ChannelMember(nick = "alice", prefixSymbol = "", rolePriority = 5),
        )

        assertThat(
            TopicPermissionChecker.canEditTopic(
                channel = sampleChannel(isTopicProtected = true),
                members = members,
                myNick = "ELENA",
                isConnected = true,
            ),
        ).isTrue()

        assertThat(
            TopicPermissionChecker.canEditTopic(
                channel = sampleChannel(isTopicProtected = true),
                members = members,
                myNick = "kai",
                isConnected = true,
            ),
        ).isTrue()

        assertThat(
            TopicPermissionChecker.canEditTopic(
                channel = sampleChannel(isTopicProtected = false),
                members = members,
                myNick = "alice",
                isConnected = true,
            ),
        ).isTrue()
    }

    @Test
    fun `blocks topic edits when disconnected not joined or direct message`() {
        val members = listOf(ChannelMember(nick = "elena", prefixSymbol = "@", rolePriority = 2))

        assertThat(
            TopicPermissionChecker.topicEditBlockReason(
                channel = sampleChannel(isTopicProtected = false),
                members = members,
                myNick = "elena",
                isConnected = false,
            ),
        ).isEqualTo(TopicEditBlockReason.DISCONNECTED)

        assertThat(
            TopicPermissionChecker.topicEditBlockReason(
                channel = sampleChannel(isJoined = false, isTopicProtected = false),
                members = members,
                myNick = "elena",
                isConnected = true,
            ),
        ).isEqualTo(TopicEditBlockReason.NOT_JOINED)

        assertThat(
            TopicPermissionChecker.topicEditBlockReason(
                channel = sampleChannel(type = ChannelType.DIRECT_MESSAGE, isTopicProtected = false),
                members = members,
                myNick = "elena",
                isConnected = true,
            ),
        ).isEqualTo(TopicEditBlockReason.NOT_A_CHANNEL)
    }
}
