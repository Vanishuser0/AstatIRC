package app.astat.irc.core.irc.sandbox

import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.irc.session.IrcEvent
import app.astat.irc.core.irc.session.IrcSession
import app.astat.irc.core.model.ChannelDirectoryEntry
import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.ConnectionState
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.ReplyPreview
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Built-in interactive IRCv3 sandbox session so UI physics, glassmorphism,
 * typing indicators, reactions, code blocks, and swipe-to-reply work out of the box.
 */
class DemoSandboxIrcSession(
    override val config: IrcServerConfig,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : IrcSession {

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _events = MutableSharedFlow<IrcEvent>(extraBufferCapacity = 256)
    override val events: SharedFlow<IrcEvent> = _events.asSharedFlow()

    private var seeded = false
    private val knownMessages = LinkedHashMap<String, ChatMessage>()

    override suspend fun connect() {
        _connectionState.value = ConnectionState.Connecting
        _events.emit(IrcEvent.ConnectionStateChanged(config.id, ConnectionState.Connecting))
        delay(280)

        val caps = persistentSetOf(
            "message-tags",
            "server-time",
            "batch",
            "echo-message",
            "draft/chathistory",
            "sasl",
        )
        val connected = ConnectionState.Connected(
            serverName = config.name,
            activeCapabilities = caps,
            latencyMs = 14,
        )
        _connectionState.value = connected
        _events.emit(IrcEvent.ConnectionStateChanged(config.id, connected))

        if (!seeded) {
            seeded = true
            emitInitialSandboxState()
        }
    }

    override suspend fun disconnect() {
        _connectionState.value = ConnectionState.Disconnected
        _events.emit(IrcEvent.ConnectionStateChanged(config.id, ConnectionState.Disconnected))
    }

    override suspend fun joinChannel(channel: String, key: String?) {
        val normalized = ChannelSummary.normalizeChannelName(channel)
        if (normalized.isEmpty()) return
        val now = System.currentTimeMillis()
        val msg = buildMessage(
            target = normalized,
            sender = "ChanServ",
            text = "Welcome to $normalized — IRCv3 history & tags enabled.",
            timestamp = now,
            kind = MessageKind.SYSTEM,
        )
        _events.emit(IrcEvent.MessageReceived(config.id, msg))
        _events.emit(IrcEvent.MembersSnapshot(config.id, normalized, defaultMembers()))
    }

    override suspend fun partChannel(channel: String, reason: String?) {
        _events.emit(IrcEvent.SelfPartedChannel(config.id, channel))
    }

    override suspend fun sendMessage(target: String, text: String, replyToMsgId: String?) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        val replyTarget = replyToMsgId?.let { knownMessages[it] }
        val msg = buildMessage(
            target = target,
            sender = config.nickname,
            text = clean,
            timestamp = now,
            replyTo = replyTarget?.let {
                ReplyPreview(
                    messageId = it.msgId,
                    senderNick = it.senderNick,
                    excerpt = IrcTextFormatter.stripFormatting(it.rawContent).take(80),
                )
            },
            isMine = true,
        )
        knownMessages[msg.msgId] = msg
        _events.emit(IrcEvent.MessageReceived(config.id, msg))

        scope.launch {
            delay(320)
            val responder = if (target == "Elena") "Elena" else "Linus"
            _events.emit(IrcEvent.TypingChanged(config.id, target, responder, active = true))
            delay(1_050)
            _events.emit(IrcEvent.TypingChanged(config.id, target, responder, active = false))

            val replyText = when {
                clean.contains("code", ignoreCase = true) || clean.contains("kotlin", ignoreCase = true) ->
                    "${config.nickname}: Here is the spring preset we use:\n```kotlin\nspring(dampingRatio = 0.78f, stiffness = 380f)\n```"
                replyToMsgId != null ->
                    "${config.nickname}: Nice catch on that reply thread! Looks super smooth."
                else ->
                    "${config.nickname}: Received via IRCv3 echo-message — try swiping left on any bubble to reply or long-pressing to react!"
            }
            val botMsg = buildMessage(
                target = target,
                sender = responder,
                text = replyText,
                timestamp = System.currentTimeMillis(),
                replyTo = ReplyPreview(
                    messageId = msg.msgId,
                    senderNick = config.nickname,
                    excerpt = clean.take(64),
                ),
            )
            knownMessages[botMsg.msgId] = botMsg
            _events.emit(IrcEvent.MessageReceived(config.id, botMsg))
        }
    }

    override suspend fun sendReaction(
        target: String,
        targetMsgId: String,
        emoji: String,
        remove: Boolean,
    ) {
        _events.emit(
            IrcEvent.ReactionUpdated(
                serverId = config.id,
                target = target,
                targetMsgId = targetMsgId,
                emoji = emoji,
                senderNick = config.nickname,
                removed = remove,
            ),
        )
    }

    override suspend fun sendAction(target: String, actionText: String) {
        val clean = actionText.trim()
        if (clean.isEmpty()) return
        val msg = buildMessage(
            target = target,
            sender = config.nickname,
            text = clean,
            timestamp = System.currentTimeMillis(),
            kind = MessageKind.ACTION,
            isMine = true,
        )
        knownMessages[msg.msgId] = msg
        _events.emit(IrcEvent.MessageReceived(config.id, msg))
    }

    override suspend fun sendNotice(target: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val msg = buildMessage(
            target = target,
            sender = config.nickname,
            text = clean,
            timestamp = System.currentTimeMillis(),
            kind = MessageKind.NOTICE,
            isMine = true,
        )
        knownMessages[msg.msgId] = msg
        _events.emit(IrcEvent.MessageReceived(config.id, msg))
    }

    override suspend fun sendTyping(target: String, active: Boolean) = Unit

    override suspend fun changeNick(newNick: String) {
        val clean = newNick.trim()
        if (clean.isEmpty()) return
        _events.emit(IrcEvent.SelfNickChanged(config.id, clean))
    }

    override suspend fun requestWhois(nick: String) {
        val clean = nick.trim()
        if (clean.isEmpty()) return
        _events.emit(
            IrcEvent.WhoisResultReceived(
                serverId = config.id,
                nick = clean,
                summary = "$clean (~demo@sandbox.astat.irc) · Interactive Sandbox Member",
            ),
        )
    }

    override suspend fun setTopic(channel: String, topic: String?) {
        val isProtected = when (channel.lowercase()) {
            "#android-dev" -> false
            else -> true
        }
        val isSelfOp = channel.equals("#ircv3-spec", ignoreCase = true)
        if (isProtected && !isSelfOp) {
            val err = buildMessage(
                target = channel,
                sender = "*",
                text = "[482] $channel: You're not channel operator (+t)",
                timestamp = System.currentTimeMillis(),
                kind = MessageKind.SYSTEM,
            )
            _events.emit(IrcEvent.MessageReceived(config.id, err))
            return
        }
        val next = topic?.trim() ?: return
        _events.emit(IrcEvent.TopicChanged(config.id, channel, next))
    }

    override suspend fun kickUser(channel: String, nick: String, reason: String?) {
        _events.emit(IrcEvent.MemberParted(config.id, channel, nick))
    }

    override suspend fun setAway(reason: String?) {
        _events.emit(IrcEvent.MemberAwayChanged(config.id, config.nickname, !reason.isNullOrBlank()))
    }

    override suspend fun sendRawLine(raw: String) {
        _events.emit(IrcEvent.LogLine(config.id, "-> [SANDBOX] $raw"))
    }

    override suspend fun markRead(target: String, timestampIso: String?) = Unit

    override suspend fun requestChatHistory(target: String, afterIsoTimestamp: String?, limit: Int) = Unit

    override suspend fun requestChatHistoryBefore(target: String, beforeIsoTimestamp: String, limit: Int) = Unit

    override suspend fun requestChannelList() {
        _events.emit(
            IrcEvent.ChannelDirectoryUpdated(
                serverId = config.id,
                entries = listOf(
                    ChannelDirectoryEntry(
                        serverId = config.id,
                        serverName = config.name,
                        channelName = "#design-motion",
                        memberCount = 42,
                        topic = "Jetpack Compose spring physics, Haze blur & M3 Expressive UI",
                        isJoined = true,
                    ),
                    ChannelDirectoryEntry(
                        serverId = config.id,
                        serverName = config.name,
                        channelName = "#android-dev",
                        memberCount = 128,
                        topic = "Kotlin 2.2, Room offline-first & Android 15/16 edge-to-edge",
                        isJoined = true,
                    ),
                    ChannelDirectoryEntry(
                        serverId = config.id,
                        serverName = config.name,
                        channelName = "#ircv3-spec",
                        memberCount = 67,
                        topic = "IRCv3 chathistory, message-tags, +draft/reply & Soju bouncers",
                        isJoined = true,
                    ),
                    ChannelDirectoryEntry(
                        serverId = config.id,
                        serverName = config.name,
                        channelName = "#rust-wayland",
                        memberCount = 93,
                        topic = "Systems programming, compositors & low-latency rendering",
                        isJoined = false,
                    ),
                ),
            ),
        )
    }

    private suspend fun emitInitialSandboxState() {
        val now = System.currentTimeMillis()
        val m1 = buildMessage(
            target = "#design-motion",
            sender = "Elena",
            text = "Morning everyone! Just landed the new `GlassSurface` progressive blur with API 28 fallback.",
            timestamp = now - 14 * 60_000L,
            fixedMsgId = "demo-seed-m1",
        )
        val m2 = buildMessage(
            target = "#design-motion",
            sender = "Elena",
            text = "Swipe any bubble horizontally to trigger the rubber-band reply gesture, or long-press to blur the backdrop and react.",
            timestamp = now - 13 * 60_000L - 30_000L,
            fixedMsgId = "demo-seed-m2",
        )
        val m3 = buildMessage(
            target = "#design-motion",
            sender = "Linus",
            text = "${config.nickname}: Can you verify how the bubble corners morph when messages are grouped?\n```kotlin\nval topCorner by animateDpAsState(targetValue = 4.dp)\n```",
            timestamp = now - 9 * 60_000L,
            replyTo = ReplyPreview(m1.msgId, "Elena", "Just landed the new GlassSurface progressive blur..."),
            fixedMsgId = "demo-seed-m3",
        )
        val m4 = buildMessage(
            target = "#design-motion",
            sender = config.nickname,
            text = "Testing consecutive bubble grouping right now — corners seamlessly tighten from 20dp to 4dp!",
            timestamp = now - 6 * 60_000L,
            isMine = true,
            fixedMsgId = "demo-seed-m4",
        )
        val m5 = buildMessage(
            target = "#design-motion",
            sender = config.nickname,
            text = "Also check out this untrusted external image privacy guard example: https://example.org/preview/wireframe.png",
            timestamp = now - 5 * 60_000L - 30_000L,
            isMine = true,
            fixedMsgId = "demo-seed-m5",
        )
        val m6 = buildMessage(
            target = "#design-motion",
            sender = "Mina",
            text = "And here is a trusted HTTPS image card: https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=800",
            timestamp = now - 2 * 60_000L,
            fixedMsgId = "demo-seed-m6",
        )

        val dev1 = buildMessage(
            target = "#android-dev",
            sender = "Kai",
            text = "Friendly reminder: keep `@Immutable` or `ImmutableList` on all Compose row models so LazyColumn hits 120fps.",
            timestamp = now - 28 * 60_000L,
            fixedMsgId = "demo-seed-dev1",
        )
        val dev2 = buildMessage(
            target = "#android-dev",
            sender = "Linus",
            text = "${config.nickname}: Room composite index `(serverId, target, timestampEpochMs)` keeps history queries sub-millisecond.",
            timestamp = now - 19 * 60_000L,
            fixedMsgId = "demo-seed-dev2",
        )

        val spec1 = buildMessage(
            target = "#ircv3-spec",
            sender = "Sora",
            text = "\u0002IRCv3 tip:\u000F Combining `batch` + `draft/chathistory` lets mobile clients wake up and backfill cleanly without burning battery.",
            timestamp = now - 42 * 60_000L,
            fixedMsgId = "demo-seed-spec1",
        )

        val dm1 = buildMessage(
            target = "Elena",
            sender = "Elena",
            text = "Hey! Let me know what you think of the floating glass dock transitions when entering a chat.",
            timestamp = now - 11 * 60_000L,
            fixedMsgId = "demo-seed-dm1",
        )

        val all = listOf(m1, m2, m3, m4, m5, m6, dev1, dev2, spec1, dm1)
        all.forEach { knownMessages[it.msgId] = it }

        _events.emit(IrcEvent.TopicChanged(config.id, "#design-motion", "Jetpack Compose spring physics, Haze blur & M3 Expressive UI"))
        _events.emit(IrcEvent.TopicChanged(config.id, "#android-dev", "Kotlin 2.2, Room offline-first & Android 15/16 edge-to-edge"))
        _events.emit(IrcEvent.TopicChanged(config.id, "#ircv3-spec", "IRCv3 chathistory, message-tags, +draft/reply & Soju bouncers"))

        _events.emit(IrcEvent.HistoryBatchReceived(config.id, "#design-motion", listOf(m1, m2, m3, m4, m5, m6)))
        _events.emit(IrcEvent.HistoryBatchReceived(config.id, "#android-dev", listOf(dev1, dev2)))
        _events.emit(IrcEvent.HistoryBatchReceived(config.id, "#ircv3-spec", listOf(spec1)))
        _events.emit(IrcEvent.HistoryBatchReceived(config.id, "Elena", listOf(dm1)))

        _events.emit(IrcEvent.ReactionUpdated(config.id, "#design-motion", m1.msgId, "🚀", "Linus", removed = false))
        _events.emit(IrcEvent.ReactionUpdated(config.id, "#design-motion", m1.msgId, "❤️", "Mina", removed = false))
        _events.emit(IrcEvent.ReactionUpdated(config.id, "#design-motion", m3.msgId, "👍", "Elena", removed = false))

        _events.emit(IrcEvent.MembersSnapshot(config.id, "#design-motion", defaultMembers(selfIsOp = false)))
        _events.emit(IrcEvent.MembersSnapshot(config.id, "#android-dev", defaultMembers(selfIsOp = false)))
        _events.emit(IrcEvent.MembersSnapshot(config.id, "#ircv3-spec", defaultMembers(selfIsOp = true)))
        _events.emit(IrcEvent.ChannelModeStateUpdated(config.id, "#design-motion", "+nt", isTopicProtected = true))
        _events.emit(IrcEvent.ChannelModeStateUpdated(config.id, "#android-dev", "+n", isTopicProtected = false))
        _events.emit(IrcEvent.ChannelModeStateUpdated(config.id, "#ircv3-spec", "+nt", isTopicProtected = true))
        requestChannelList()
    }

    private fun defaultMembers(selfIsOp: Boolean = false): List<ChannelMember> = listOf(
        ChannelMember(nick = "Elena", prefixSymbol = "@", rolePriority = 2, accountName = "elena"),
        ChannelMember(nick = "Linus", prefixSymbol = "@", rolePriority = 2, accountName = "linus"),
        ChannelMember(nick = "Mina", prefixSymbol = "+", rolePriority = 4, accountName = "mina"),
        ChannelMember(nick = "Kai", prefixSymbol = "+", rolePriority = 4, accountName = "kai"),
        ChannelMember(nick = "Sora", prefixSymbol = "", rolePriority = 5, isAway = true),
        ChannelMember(
            nick = config.nickname,
            prefixSymbol = if (selfIsOp) "@" else "",
            rolePriority = if (selfIsOp) 2 else 5,
        ),
    )

    private fun buildMessage(
        target: String,
        sender: String,
        text: String,
        timestamp: Long,
        kind: MessageKind = MessageKind.CHAT,
        replyTo: ReplyPreview? = null,
        isMine: Boolean = false,
        fixedMsgId: String? = null,
    ): ChatMessage {
        val msgId = fixedMsgId ?: "demo-${UUID.randomUUID()}"
        val parsed = IrcTextFormatter.format(text)
        return ChatMessage(
            id = "${config.id}::$msgId",
            serverId = config.id,
            target = target,
            msgId = msgId,
            senderNick = sender,
            senderColorSeed = IrcTextFormatter.nickColorSeed(sender),
            timestampEpochMs = timestamp,
            rawContent = text,
            formattedSpans = parsed.spans,
            mediaAttachments = parsed.mediaAttachments,
            replyTo = replyTo,
            kind = kind,
            isMine = isMine,
            isMention = !isMine && (
                !target.startsWith("#") || IrcTextFormatter.containsMention(text, config.nickname)
                ),
            rawIrcLine = "@time=demo;msgid=$msgId :$sender!demo@astat.irc PRIVMSG $target :$text",
        )
    }
}
