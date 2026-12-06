package app.astat.irc.core.model

enum class TopicEditBlockReason {
    NOT_A_CHANNEL,
    NOT_JOINED,
    DISCONNECTED,
    TOPIC_LOCKED_NEEDS_OP,
}

object TopicPermissionChecker {
    /** Role priority <= 3 corresponds to half-op (%), op (@), admin (&), or founder (~). */
    const val PRIVILEGED_MAX_PRIORITY = 3

    fun canEditTopic(
        channel: ChannelSummary?,
        members: List<ChannelMember>,
        myNick: String,
        isConnected: Boolean,
    ): Boolean = topicEditBlockReason(channel, members, myNick, isConnected) == null

    fun topicEditBlockReason(
        channel: ChannelSummary?,
        members: List<ChannelMember>,
        myNick: String,
        isConnected: Boolean,
    ): TopicEditBlockReason? {
        if (channel == null || channel.type != ChannelType.CHANNEL) {
            return TopicEditBlockReason.NOT_A_CHANNEL
        }
        if (!channel.isJoined) {
            return TopicEditBlockReason.NOT_JOINED
        }
        if (!isConnected) {
            return TopicEditBlockReason.DISCONNECTED
        }
        val myMember = if (myNick.isNotBlank()) {
            members.firstOrNull { it.nick.equals(myNick, ignoreCase = true) }
        } else {
            null
        }
        val isPrivileged = (myMember?.rolePriority ?: Int.MAX_VALUE) <= PRIVILEGED_MAX_PRIORITY
        // Standard IRC channels default to +nt; only unlock for non-ops when -t is observed.
        val topicProtected = channel.isTopicProtected ?: true
        return if (topicProtected && !isPrivileged) {
            TopicEditBlockReason.TOPIC_LOCKED_NEEDS_OP
        } else {
            null
        }
    }
}
