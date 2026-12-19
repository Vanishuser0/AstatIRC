package app.astat.irc.core.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import app.astat.irc.core.data.service.ChatNotificationHelper
import app.astat.irc.core.data.service.IrcConnectionForegroundService
import app.astat.irc.core.database.dao.AstatDao
import app.astat.irc.core.database.entity.ChannelEntity
import app.astat.irc.core.database.entity.MessageEntity
import app.astat.irc.core.database.entity.MessageTranslationEntity
import app.astat.irc.core.database.entity.ReactionEntity
import app.astat.irc.core.database.mapper.toEntity
import app.astat.irc.core.database.mapper.toModel
import app.astat.irc.core.database.prefs.PreferencesStorage
import app.astat.irc.core.irc.command.ParsedSlashCommand
import app.astat.irc.core.irc.command.SlashCommandParser
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.irc.net.HostAddressResolver
import app.astat.irc.core.irc.protocol.IrcModeParser
import app.astat.irc.core.irc.sandbox.DemoSandboxIrcSession
import app.astat.irc.core.irc.session.ClientCertificateProvider
import app.astat.irc.core.irc.session.IrcEvent
import app.astat.irc.core.irc.session.IrcSession
import app.astat.irc.core.irc.session.TlsIrcSession
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.ChannelDirectoryEntry
import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChannelType
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.ConnectionState
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.KeepAlivePolicy
import app.astat.irc.core.model.MentionItem
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.MessageTranslationState
import app.astat.irc.core.model.ServerStateSummary
import app.astat.irc.core.model.TranslationStatus
import app.astat.irc.core.model.TypingUser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AstatRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: AstatDao,
    private val preferencesStorage: PreferencesStorage,
    private val clientCertificateProvider: ClientCertificateProvider,
    private val hostAddressResolver: HostAddressResolver,
    private val notificationHelper: ChatNotificationHelper,
) : AstatRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initMutex = Mutex()
    private val serverOrderMutex = Mutex()
    private val channelMutex = Mutex()
    private var initialized = false
    private var networkCallbackRegistered = false

    private val sessions = ConcurrentHashMap<String, IrcSession>()
    private val sessionJobs = ConcurrentHashMap<String, Job>()
    private val whoisContextChannel = ConcurrentHashMap<String, String>()

    private val connectionStates = MutableStateFlow<Map<String, ConnectionState>>(emptyMap())
    private val serverLogsMap = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    private val membersMap = MutableStateFlow<Map<String, List<ChannelMember>>>(emptyMap())
    private val channelModesMap = MutableStateFlow<Map<String, ChannelModeSnapshot>>(emptyMap())
    private val typingMap = MutableStateFlow<Map<String, List<TypingUser>>>(emptyMap())
    private val directoryMap = MutableStateFlow<Map<String, List<ChannelDirectoryEntry>>>(emptyMap())
    private val messageLimitMap = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val activeChannelId = MutableStateFlow<String?>(null)
    private val appInForeground = MutableStateFlow(true)

    init {
        repoScope.launch {
            while (isActive) {
                delay(2_000L)
                val now = System.currentTimeMillis()
                typingMap.update { current ->
                    var changed = false
                    val next = current.mapValues { (_, list) ->
                        val filtered = list.filter { it.expiresAtEpochMs > now }
                        if (filtered.size != list.size) changed = true
                        filtered
                    }
                    if (changed) next else current
                }
            }
        }
    }

    override suspend fun ensureInitialized() {
        initMutex.withLock {
            if (initialized) return
            initialized = true

            val prefs = preferencesStorage.preferences.first()
            if (dao.serverCount() == 0 && !prefs.hasSeededDemoSandbox) {
                val demoConfig = IrcServerConfig(
                    id = DEMO_SERVER_ID,
                    name = "Astat Playground",
                    host = "sandbox.astat.irc",
                    port = 6697,
                    useTls = true,
                    nickname = prefs.defaultNickname,
                    username = "astat",
                    realname = "AstatIRC User",
                    autoJoinChannels = persistentListOf("#design-motion", "#android-dev", "#ircv3-spec"),
                    isSandboxDemo = true,
                    keepAliveForeground = false,
                    createdAtEpochMs = System.currentTimeMillis(),
                    sortOrder = 0,
                )
                dao.upsertServer(demoConfig.toEntity())
                preferencesStorage.update { it.copy(hasSeededDemoSandbox = true) }
            } else if (!prefs.hasSeededDemoSandbox && dao.serverCount() > 0) {
                preferencesStorage.update { it.copy(hasSeededDemoSandbox = true) }
            }

            registerNetworkMonitor()
            val servers = dao.getServersOnce().map { it.toModel() }
            servers.forEach { connectServerInternal(it) }
        }
    }

    override fun setAppForeground(inForeground: Boolean) {
        appInForeground.value = inForeground
        if (inForeground) {
            activeChannelId.value?.let { active ->
                repoScope.launch { markChannelRead(active) }
            }
        }
    }

    override fun setActiveChannel(channelId: String?) {
        activeChannelId.value = channelId
        if (channelId != null) {
            notificationHelper.clearChannel(channelId)
        }
    }

    private fun registerNetworkMonitor() {
        if (networkCallbackRegistered) return
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        repoScope.launch {
                            val states = connectionStates.value
                            val servers = dao.getServersOnce().map { it.toModel() }
                            for (srv in servers) {
                                val st = states[srv.id]
                                if (!srv.isSandboxDemo &&
                                    (st is ConnectionState.Reconnecting || st is ConnectionState.Error)
                                ) {
                                    connectServerInternal(srv)
                                }
                            }
                        }
                    }
                },
            )
            networkCallbackRegistered = true
        }
    }

    override fun observeServers(): Flow<ImmutableList<ServerStateSummary>> =
        combine(
            dao.observeServers(),
            connectionStates,
        ) { entities, states ->
            entities.map { entity ->
                val model = entity.toModel()
                ServerStateSummary(
                    config = model,
                    connectionState = states[model.id] ?: ConnectionState.Disconnected,
                )
            }.toImmutableList()
        }

    override fun observeServerLogs(serverId: String): Flow<ImmutableList<String>> =
        serverLogsMap.map { it[serverId].orEmpty().toImmutableList() }

    override fun observeChannels(): Flow<ImmutableList<ChannelSummary>> =
        combine(
            dao.observeJoinedChannels(),
            channelModesMap,
        ) { list, modes ->
            list.map { entity ->
                val base = entity.toModel()
                val modeSnapshot = modes[base.id]
                if (modeSnapshot != null) {
                    base.copy(
                        activeModes = modeSnapshot.activeModes,
                        isTopicProtected = modeSnapshot.isTopicProtected,
                    )
                } else {
                    base
                }
            }.toImmutableList()
        }

    override fun observeChannel(channelId: String): Flow<ChannelSummary?> =
        combine(
            dao.observeChannel(channelId),
            channelModesMap,
        ) { entity, modes ->
            val base = entity?.toModel() ?: return@combine null
            val modeSnapshot = modes[base.id]
            if (modeSnapshot != null) {
                base.copy(
                    activeModes = modeSnapshot.activeModes,
                    isTopicProtected = modeSnapshot.isTopicProtected,
                )
            } else {
                base
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeMessages(channelId: String): Flow<ImmutableList<ChatMessage>> {
        val parts = splitChannelId(channelId) ?: return flowOf(persistentListOf())
        val (serverId, targetNorm) = parts
        return messageLimitMap
            .map { it[channelId] ?: 500 }
            .distinctUntilChanged()
            .flatMapLatest { limit ->
                combine(
                    dao.observeMessages(serverId, targetNorm, limit),
                    dao.observeReactions(serverId, targetNorm),
                    dao.observeServers(),
                ) { messages, reactions, servers ->
                    val myNick = servers.firstOrNull { it.id == serverId }?.nickname ?: "AstatUser"
                    BubbleGrouper.buildMessages(messages, reactions, myNick)
                }
            }
    }

    override fun observeMentions(): Flow<ImmutableList<MentionItem>> =
        combine(
            dao.observeMentions(),
            dao.observeServers(),
        ) { messages, servers ->
            val serverNameMap = servers.associate { it.id to it.name }
            messages.map { msg ->
                val isDm = !msg.targetDisplay.startsWith("#") && !msg.targetDisplay.startsWith("&")
                MentionItem(
                    messageId = msg.id,
                    serverId = msg.serverId,
                    serverName = serverNameMap[msg.serverId] ?: msg.serverId,
                    target = msg.targetDisplay,
                    senderNick = msg.senderNick,
                    excerpt = IrcTextFormatter.stripFormatting(msg.rawContent),
                    timestampEpochMs = msg.timestampEpochMs,
                    isDirectMessage = isDm,
                )
            }.toImmutableList()
        }

    override fun observeChannelMembers(channelId: String): Flow<ImmutableList<ChannelMember>> =
        membersMap.map { it[channelId].orEmpty().toImmutableList() }

    override fun observeTypingUsers(channelId: String): Flow<ImmutableList<TypingUser>> =
        typingMap.map { it[channelId].orEmpty().toImmutableList() }

    override fun observeChannelDirectory(): Flow<ImmutableList<ChannelDirectoryEntry>> =
        combine(
            directoryMap,
            dao.observeJoinedChannels(),
        ) { map, joined ->
            val joinedIds = joined.map { it.id }.toHashSet()
            map.values
                .flatten()
                .distinctBy { ChannelSummary.channelId(it.serverId, it.channelName) }
                .map { entry ->
                    val id = ChannelSummary.channelId(entry.serverId, entry.channelName)
                    entry.copy(isJoined = id in joinedIds)
                }
                .toImmutableList()
        }

    override fun observePreferences(): Flow<AppPreferences> = preferencesStorage.preferences

    override suspend fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        preferencesStorage.update(transform)
        syncForegroundServiceState()
    }

    override suspend fun addAndConnectServer(config: IrcServerConfig) {
        val resolvedConfig = serverOrderMutex.withLock {
            val existing = dao.getServersOnce()
            val nextConfig = if (existing.any { it.id == config.id }) {
                config
            } else {
                val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
                config.copy(sortOrder = nextOrder)
            }
            dao.upsertServer(nextConfig.toEntity())
            nextConfig
        }
        connectServerInternal(resolvedConfig)
    }

    override suspend fun reorderServers(orderedServerIds: List<String>) {
        serverOrderMutex.withLock {
            dao.reorderServers(orderedServerIds)
        }
    }

    override suspend fun moveServer(serverId: String, direction: Int) {
        if (direction == 0) return
        serverOrderMutex.withLock {
            val ordered = dao.getServersOnce().map { it.id }.toMutableList()
            val idx = ordered.indexOf(serverId)
            val targetIdx = idx + direction
            if (idx >= 0 && targetIdx in ordered.indices) {
                val moving = ordered.removeAt(idx)
                ordered.add(targetIdx, moving)
                dao.reorderServers(ordered)
            }
        }
    }

    override suspend fun deleteServer(serverId: String) {
        disconnectServer(serverId)
        dao.deleteReactionsForServer(serverId)
        dao.deleteMessagesForServer(serverId)
        dao.deleteTranslationsForServer("$serverId::")
        dao.deleteChannelsForServer(serverId)
        dao.deleteServer(serverId)
        val prefix = "$serverId::"
        directoryMap.update { it - serverId }
        serverLogsMap.update { it - serverId }
        membersMap.update { current -> current.filterKeys { !it.startsWith(prefix) } }
        typingMap.update { current -> current.filterKeys { !it.startsWith(prefix) } }
        if (activeChannelId.value?.startsWith(prefix) == true) {
            activeChannelId.value = null
        }
        preferencesStorage.update { it.copy(hasSeededDemoSandbox = true) }
        syncForegroundServiceState()
    }

    override suspend fun connectServer(serverId: String) {
        val server = dao.getServersOnce().firstOrNull { it.id == serverId }?.toModel() ?: return
        connectServerInternal(server)
    }

    override suspend fun disconnectServer(serverId: String) {
        sessionJobs.remove(serverId)?.cancel()
        sessions.remove(serverId)?.disconnect()
        connectionStates.update { it + (serverId to ConnectionState.Disconnected) }
        syncForegroundServiceState()
    }

    override suspend fun disconnectAll() {
        val ids = sessions.keys().toList()
        ids.forEach { disconnectServer(it) }
    }

    override suspend fun joinChannel(serverId: String, channelName: String, key: String?) {
        val normalized = ChannelSummary.normalizeChannelName(channelName)
        if (normalized.isEmpty()) return
        val server = dao.getServersOnce().firstOrNull { it.id == serverId }?.toModel() ?: return
        val channelId = ChannelSummary.channelId(serverId, normalized)
        channelMutex.withLock {
            val insertedId = dao.insertChannelIgnore(
                ChannelEntity(
                    id = channelId,
                    serverId = serverId,
                    serverName = server.name,
                    target = normalized,
                    targetNormalized = normalized.lowercase(),
                    type = ChannelType.CHANNEL.name,
                    topic = "",
                    lastMessagePreview = "",
                    lastSenderNick = "",
                    lastTimestampEpochMs = System.currentTimeMillis(),
                    unreadCount = 0,
                    mentionCount = 0,
                    memberCount = 0,
                    isJoined = true,
                ),
            )
            if (insertedId == -1L) {
                dao.updateChannelJoined(channelId, true)
            }
        }
        sessions[serverId]?.joinChannel(normalized, key)
    }

    override suspend fun partChannel(channelId: String, reason: String?) {
        val channel = dao.getChannelOnce(channelId) ?: return
        if (channel.type == ChannelType.CHANNEL.name) {
            sessions[channel.serverId]?.partChannel(channel.target, reason)
        }
        dao.updateChannelJoined(channelId, false)
        dao.clearChannelUnread(channelId)
        notificationHelper.clearChannel(channelId)
        if (activeChannelId.value == channelId) {
            activeChannelId.value = null
        }
    }

    override suspend fun openDirectMessage(serverId: String, targetNick: String): String {
        val cleanNick = targetNick.trim()
        val channelId = ChannelSummary.channelId(serverId, cleanNick)
        val server = dao.getServersOnce().firstOrNull { it.id == serverId }?.toModel()
        channelMutex.withLock {
            val insertedId = dao.insertChannelIgnore(
                ChannelEntity(
                    id = channelId,
                    serverId = serverId,
                    serverName = server?.name ?: serverId,
                    target = cleanNick,
                    targetNormalized = cleanNick.lowercase(),
                    type = ChannelType.DIRECT_MESSAGE.name,
                    topic = "",
                    lastMessagePreview = "",
                    lastSenderNick = "",
                    lastTimestampEpochMs = System.currentTimeMillis(),
                    unreadCount = 0,
                    mentionCount = 0,
                    memberCount = 2,
                    isJoined = true,
                ),
            )
            if (insertedId == -1L) {
                dao.updateChannelJoined(channelId, true)
            }
        }
        return channelId
    }

    override suspend fun markChannelRead(channelId: String) {
        activeChannelId.value = channelId
        dao.clearChannelUnread(channelId)
        notificationHelper.clearChannel(channelId)
        val channel = dao.getChannelOnce(channelId) ?: return
        val tsMs = channel.lastTimestampEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        sessions[channel.serverId]?.markRead(channel.target, Instant.ofEpochMilli(tsMs).toString())
    }

    override suspend fun markAllRead() {
        dao.clearAllUnread()
        notificationHelper.clearAll()
    }

    override suspend fun clearChannelMessages(channelId: String) {
        val parts = splitChannelId(channelId) ?: return
        val (serverId, targetNorm) = parts
        dao.deleteReactionsForChannel(serverId, targetNorm)
        dao.deleteMessagesForChannel(serverId, targetNorm)
        dao.deleteTranslationsForChannel(channelId)
        dao.clearChannelUnread(channelId)
        notificationHelper.clearChannel(channelId)
    }

    override suspend fun loadOlderMessages(channelId: String) {
        messageLimitMap.update { current ->
            val currentLimit = current[channelId] ?: 500
            current + (channelId to (currentLimit + 200).coerceAtMost(5_000))
        }
        val channel = dao.getChannelOnce(channelId) ?: return
        val oldestMs = dao.getOldestMessageTimestamp(channel.serverId, channel.targetNormalized) ?: return
        val iso = Instant.ofEpochMilli(oldestMs).toString()
        val session = sessions[channel.serverId]
        session?.requestChatHistoryBefore(channel.target, iso, limit = 60)
        session?.requestZncPlayback(channel.target, fromEpochMs = null, toEpochMs = (oldestMs - 1L).coerceAtLeast(0L))
    }

    override suspend fun searchMessages(channelId: String, query: String): ImmutableList<ChatMessage> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return persistentListOf()
        val parts = splitChannelId(channelId) ?: return persistentListOf()
        val (serverId, targetNorm) = parts
        val entities = dao.searchMessagesInChannel(serverId, targetNorm, cleanQuery)
        val myNick = dao.getServersOnce().firstOrNull { it.id == serverId }?.nickname ?: "AstatUser"
        return BubbleGrouper.buildMessages(entities, emptyList(), myNick)
    }

    override suspend fun sendMessage(
        channelId: String,
        text: String,
        replyToMessage: ChatMessage?,
    ): SendActionResult {
        val channel = dao.getChannelOnce(channelId) ?: return SendActionResult.Sent
        val server = dao.getServersOnce().firstOrNull { it.id == channel.serverId }?.toModel()
            ?: return SendActionResult.Sent
        val session = sessions[channel.serverId]

        when (val parsed = SlashCommandParser.parse(text)) {
            is ParsedSlashCommand.SendPlainMessage -> {
                if (parsed.text.isEmpty()) return SendActionResult.Sent
                if (session == null) {
                    emitLocalSystemNotice(server, channel.target, "Server is currently disconnected.")
                } else {
                    session.sendMessage(
                        target = channel.target,
                        text = parsed.text,
                        replyToMsgId = replyToMessage?.msgId,
                    )
                }
            }
            is ParsedSlashCommand.SendAction -> {
                if (session == null) {
                    emitLocalSystemNotice(server, channel.target, "Server is currently disconnected.")
                } else {
                    session.sendAction(channel.target, parsed.text)
                }
            }
            is ParsedSlashCommand.JoinChannel -> {
                joinChannel(channel.serverId, parsed.channel, parsed.key)
                return SendActionResult.NavigateToChannel(ChannelSummary.channelId(channel.serverId, parsed.channel))
            }
            is ParsedSlashCommand.PartCurrentChannel -> {
                val targetChannelId = if (!parsed.channelOverride.isNullOrBlank()) {
                    ChannelSummary.channelId(channel.serverId, parsed.channelOverride!!)
                } else {
                    channelId
                }
                partChannel(targetChannelId, parsed.reason)
                if (targetChannelId == channelId) {
                    return SendActionResult.NavigateBack
                }
            }
            is ParsedSlashCommand.ChangeNick -> {
                session?.changeNick(parsed.newNick)
            }
            is ParsedSlashCommand.WhoisUser -> {
                whoisContextChannel[channel.serverId] = channelId
                session?.requestWhois(parsed.nick)
            }
            is ParsedSlashCommand.ChannelTopic -> {
                if (parsed.topic == null) {
                    session?.setTopic(channel.target, null)
                } else {
                    session?.setTopic(channel.target, parsed.topic)
                }
            }
            is ParsedSlashCommand.KickUser -> {
                session?.kickUser(channel.target, parsed.nick, parsed.reason)
            }
            is ParsedSlashCommand.SendPrivateMessage -> {
                val destId = if (parsed.target.startsWith("#") || parsed.target.startsWith("&")) {
                    joinChannel(channel.serverId, parsed.target)
                    ChannelSummary.channelId(channel.serverId, parsed.target)
                } else {
                    openDirectMessage(channel.serverId, parsed.target)
                }
                session?.sendMessage(parsed.target, parsed.text, replyToMsgId = null)
                return SendActionResult.NavigateToChannel(destId)
            }
            is ParsedSlashCommand.SendNotice -> {
                session?.sendNotice(parsed.target, parsed.text)
            }
            is ParsedSlashCommand.SetAway -> {
                session?.setAway(parsed.reason)
                val statusMsg = if (parsed.reason.isNullOrBlank()) {
                    "Marked as back (away status cleared)."
                } else {
                    "Marked as away: ${parsed.reason}"
                }
                emitLocalSystemNotice(server, channel.target, statusMsg)
            }
            ParsedSlashCommand.ClearCurrentChannel -> {
                clearChannelMessages(channelId)
            }
            is ParsedSlashCommand.SendRaw -> {
                session?.sendRawLine(parsed.line)
            }
            is ParsedSlashCommand.UnknownOrUsageError -> {
                emitLocalSystemNotice(server, channel.target, parsed.message)
            }
        }
        return SendActionResult.Sent
    }

    override suspend fun setTopic(channelId: String, topic: String) {
        val channel = dao.getChannelOnce(channelId) ?: return
        sessions[channel.serverId]?.setTopic(channel.target, topic)
    }

    override suspend fun requestWhois(serverId: String, nick: String, sourceChannelId: String?) {
        if (!sourceChannelId.isNullOrBlank()) {
            whoisContextChannel[serverId] = sourceChannelId
        }
        sessions[serverId]?.requestWhois(nick)
    }

    private suspend fun emitLocalSystemNotice(server: IrcServerConfig, target: String, text: String) {
        val msgId = "local-sys-${UUID.randomUUID()}"
        val parsed = IrcTextFormatter.format(text)
        persistMessages(
            server = server,
            target = target,
            messages = listOf(
                ChatMessage(
                    id = "${server.id}::$msgId",
                    serverId = server.id,
                    target = target,
                    msgId = msgId,
                    senderNick = "*",
                    senderColorSeed = IrcTextFormatter.nickColorSeed("*"),
                    timestampEpochMs = System.currentTimeMillis(),
                    rawContent = text,
                    formattedSpans = parsed.spans,
                    mediaAttachments = parsed.mediaAttachments,
                    kind = MessageKind.SYSTEM,
                    isMine = false,
                    isMention = false,
                ),
            ),
            isHistoryBatch = false,
        )
    }

    override suspend fun toggleReaction(channelId: String, targetMsgId: String, emoji: String) {
        val channel = dao.getChannelOnce(channelId) ?: return
        val session = sessions[channel.serverId] ?: return
        val existing = dao.observeReactions(channel.serverId, channel.targetNormalized).first()
            .any {
                it.targetMsgId == targetMsgId &&
                    it.emoji == emoji &&
                    it.senderNick.equals(session.config.nickname, ignoreCase = true)
            }
        session.sendReaction(
            target = channel.target,
            targetMsgId = targetMsgId,
            emoji = emoji,
            remove = existing,
        )
    }

    override suspend fun notifyTyping(channelId: String, active: Boolean) {
        val channel = dao.getChannelOnce(channelId) ?: return
        sessions[channel.serverId]?.sendTyping(channel.target, active)
    }

    override suspend fun refreshChannelDirectory(serverId: String?) {
        if (serverId != null) {
            sessions[serverId]?.requestChannelList()
        } else {
            sessions.values.forEach { it.requestChannelList() }
        }
    }

    private suspend fun connectServerInternal(config: IrcServerConfig) {
        sessionJobs.remove(config.id)?.cancel()
        sessions.remove(config.id)?.disconnect()

        val session: IrcSession = if (config.isSandboxDemo) {
            DemoSandboxIrcSession(config, repoScope)
        } else {
            TlsIrcSession(
                config = config,
                parentScope = repoScope,
                clientCertificateProvider = clientCertificateProvider,
                hostAddressResolver = hostAddressResolver,
                latestMessageTimestampProvider = { dao.getLatestServerMessageTimestamp(config.id) },
            )
        }
        sessions[config.id] = session

        sessionJobs[config.id] = repoScope.launch {
            session.events.collect { event ->
                handleIrcEvent(config, event)
            }
        }
        session.connect()
        syncForegroundServiceState()
    }

    private suspend fun handleIrcEvent(server: IrcServerConfig, event: IrcEvent) {
        when (event) {
            is IrcEvent.ConnectionStateChanged -> {
                connectionStates.update { it + (event.serverId to event.state) }
                if (event.state is ConnectionState.Disconnected) {
                    val prefix = "${event.serverId}::"
                    channelModesMap.update { current ->
                        current.filterKeys { !it.startsWith(prefix) }
                    }
                }
                syncForegroundServiceState()
            }
            is IrcEvent.LogLine -> {
                serverLogsMap.update { current ->
                    val list = (current[event.serverId].orEmpty() + event.line).takeLast(300)
                    current + (event.serverId to list)
                }
            }
            is IrcEvent.SelfJoinedChannel -> {
                val channel = ensureChannelExists(server, event.target)
                dao.updateChannelJoined(channel.id, true)
            }
            is IrcEvent.SelfPartedChannel -> {
                val channelId = ChannelSummary.channelId(event.serverId, event.target)
                dao.updateChannelJoined(channelId, false)
                channelModesMap.update { it - channelId }
                notificationHelper.clearChannel(channelId)
            }
            is IrcEvent.SelfNickChanged -> {
                dao.updateServerNickname(event.serverId, event.newNick)
            }
            is IrcEvent.MessageReceived -> {
                persistMessages(server, event.message.target, listOf(event.message), isHistoryBatch = false)
            }
            is IrcEvent.HistoryBatchReceived -> {
                persistMessages(server, event.target, event.messages, isHistoryBatch = true)
            }
            is IrcEvent.ReactionUpdated -> {
                val targetNorm = event.target.lowercase()
                if (event.removed) {
                    dao.deleteReaction(event.serverId, event.targetMsgId, event.emoji, event.senderNick)
                } else {
                    dao.upsertReaction(
                        ReactionEntity(
                            id = "${event.serverId}::${event.targetMsgId}::${event.emoji}::${event.senderNick}",
                            serverId = event.serverId,
                            targetNormalized = targetNorm,
                            targetMsgId = event.targetMsgId,
                            emoji = event.emoji,
                            senderNick = event.senderNick,
                        ),
                    )
                }
            }
            is IrcEvent.TopicChanged -> {
                val channelId = ChannelSummary.channelId(event.serverId, event.target)
                ensureChannelExists(server, event.target)
                dao.updateChannelTopic(channelId, event.topic)
            }
            is IrcEvent.MembersSnapshot -> {
                val channelId = ChannelSummary.channelId(event.serverId, event.target)
                ensureChannelExists(server, event.target)
                val deduplicated = event.members.distinctBy { it.nick.lowercase() }
                membersMap.update { it + (channelId to deduplicated) }
                dao.updateChannelMemberCount(channelId, deduplicated.size)
            }
            is IrcEvent.MemberJoined -> {
                val channelId = ChannelSummary.channelId(event.serverId, event.target)
                membersMap.update { current ->
                    val existing = current[channelId].orEmpty()
                    if (existing.any { it.nick.equals(event.member.nick, ignoreCase = true) }) {
                        current
                    } else {
                        val updated = (existing + event.member).sortedWith(
                            compareBy<ChannelMember> { it.rolePriority }.thenBy { it.nick.lowercase() },
                        )
                        current + (channelId to updated)
                    }
                }
            }
            is IrcEvent.MemberParted -> {
                val channelId = ChannelSummary.channelId(event.serverId, event.target)
                membersMap.update { current ->
                    val updated = current[channelId].orEmpty()
                        .filterNot { it.nick.equals(event.nick, ignoreCase = true) }
                    current + (channelId to updated)
                }
            }
            is IrcEvent.UserQuit -> {
                val prefix = "${event.serverId}::"
                membersMap.update { current ->
                    current.mapValues { (channelId, list) ->
                        if (channelId.startsWith(prefix)) {
                            list.filterNot { it.nick.equals(event.nick, ignoreCase = true) }
                        } else {
                            list
                        }
                    }
                }
            }
            is IrcEvent.UserNickChanged -> {
                val prefix = "${event.serverId}::"
                membersMap.update { current ->
                    current.mapValues { (channelId, list) ->
                        if (!channelId.startsWith(prefix)) {
                            list
                        } else {
                            list.map { member ->
                                if (member.nick.equals(event.oldNick, ignoreCase = true)) {
                                    member.copy(nick = event.newNick)
                                } else {
                                    member
                                }
                            }
                                .distinctBy { it.nick.lowercase() }
                                .sortedWith(compareBy<ChannelMember> { it.rolePriority }.thenBy { it.nick.lowercase() })
                        }
                    }
                }
            }
            is IrcEvent.MemberAwayChanged -> {
                val prefix = "${event.serverId}::"
                membersMap.update { current ->
                    current.mapValues { (channelId, list) ->
                        if (!channelId.startsWith(prefix)) {
                            list
                        } else {
                            list.map { m ->
                                if (m.nick.equals(event.nick, ignoreCase = true)) {
                                    m.copy(isAway = event.isAway)
                                } else {
                                    m
                                }
                            }
                        }
                    }
                }
            }
            is IrcEvent.MemberAccountChanged -> {
                val prefix = "${event.serverId}::"
                membersMap.update { current ->
                    current.mapValues { (channelId, list) ->
                        if (!channelId.startsWith(prefix)) {
                            list
                        } else {
                            list.map { m ->
                                if (m.nick.equals(event.nick, ignoreCase = true)) {
                                    m.copy(accountName = event.accountName)
                                } else {
                                    m
                                }
                            }
                        }
                    }
                }
            }
            is IrcEvent.WhoisResultReceived -> {
                val targetChannelId = whoisContextChannel.remove(event.serverId)
                    ?: activeChannelId.value?.takeIf { it.startsWith("${event.serverId}::") }
                val target = targetChannelId?.let { splitChannelId(it)?.second }
                    ?.let { norm -> dao.getChannelOnce(targetChannelId)?.target ?: norm }
                if (!target.isNullOrBlank()) {
                    emitLocalSystemNotice(server, target, "WHOIS ${event.summary}")
                }
            }
            is IrcEvent.TypingChanged -> {
                val channelId = ChannelSummary.channelId(event.serverId, event.target)
                val now = System.currentTimeMillis()
                typingMap.update { current ->
                    val list = current[channelId].orEmpty()
                        .filterNot { it.nick.equals(event.nick, ignoreCase = true) }
                    val next = if (event.active) {
                        list + TypingUser(event.nick, now + 6_000L)
                    } else {
                        list
                    }
                    current + (channelId to next)
                }
            }
            is IrcEvent.ChannelDirectoryUpdated -> {
                directoryMap.update { it + (event.serverId to event.entries) }
            }
            is IrcEvent.ChannelModeStateUpdated -> {
                val channelId = ChannelSummary.channelId(event.serverId, event.target)
                channelModesMap.update { current ->
                    current + (
                        channelId to ChannelModeSnapshot(
                            activeModes = event.activeModes,
                            isTopicProtected = event.isTopicProtected,
                        )
                        )
                }
            }
            is IrcEvent.MemberModesChanged -> {
                val channelId = ChannelSummary.channelId(event.serverId, event.target)
                membersMap.update { current ->
                    val existing = current[channelId] ?: return@update current
                    val changesByNick = event.changes.groupBy { it.nick.lowercase() }
                    val updated = existing.map { member ->
                        val memberChanges = changesByNick[member.nick.lowercase()]
                        if (memberChanges.isNullOrEmpty()) {
                            member
                        } else {
                            IrcModeParser.applyMemberModeChanges(member, memberChanges)
                        }
                    }.sortedWith(compareBy<ChannelMember> { it.rolePriority }.thenBy { it.nick.lowercase() })
                    current + (channelId to updated)
                }
            }
        }
    }

    private data class ChannelModeSnapshot(
        val activeModes: String,
        val isTopicProtected: Boolean,
    )

    private suspend fun persistMessages(
        server: IrcServerConfig,
        target: String,
        messages: List<ChatMessage>,
        isHistoryBatch: Boolean,
    ) {
        if (messages.isEmpty()) return
        val channelId = ChannelSummary.channelId(server.id, target)
        val existingChannel = ensureChannelExists(server, target)

        val targetNormalized = target.lowercase()
        val dedupedInput = mutableListOf<ChatMessage>()
        for (msg in messages) {
            val isDuplicate = dao.hasSimilarMessage(
                serverId = server.id,
                targetNormalized = targetNormalized,
                senderNick = msg.senderNick,
                rawContent = msg.rawContent,
                minTimestampMs = msg.timestampEpochMs - 2_000L,
                maxTimestampMs = msg.timestampEpochMs + 2_000L,
            )
            if (!isDuplicate) {
                dedupedInput += msg
            }
        }
        if (dedupedInput.isEmpty()) return

        val entities = dedupedInput.map { msg ->
            var replyNick = msg.replyTo?.senderNick
            var replyExcerpt = msg.replyTo?.excerpt
            if (!msg.replyTo?.messageId.isNullOrBlank() && replyExcerpt.isNullOrBlank()) {
                val parent = dao.getMessageByMsgId(server.id, msg.replyTo!!.messageId)
                if (parent != null) {
                    replyNick = parent.senderNick
                    replyExcerpt = IrcTextFormatter.stripFormatting(parent.rawContent).take(80)
                }
            }
            MessageEntity(
                id = msg.id,
                serverId = server.id,
                targetNormalized = targetNormalized,
                targetDisplay = target,
                msgId = msg.msgId,
                senderNick = msg.senderNick,
                timestampEpochMs = msg.timestampEpochMs,
                rawContent = msg.rawContent,
                replyToMsgId = msg.replyTo?.messageId,
                replyToNick = replyNick,
                replyToExcerpt = replyExcerpt,
                kind = msg.kind.name,
                isMine = msg.isMine,
                isMention = msg.isMention,
                rawIrcLine = msg.rawIrcLine,
            )
        }
        val insertResults = dao.insertMessagesIgnore(entities)
        val newlyInserted = dedupedInput.filterIndexed { index, _ ->
            insertResults.getOrElse(index) { -1L } != -1L
        }
        if (newlyInserted.isEmpty()) return

        val latest = newlyInserted.maxByOrNull { it.timestampEpochMs } ?: return
        val isCurrentlyViewing = appInForeground.value && activeChannelId.value == channelId
        // Only messages strictly newer than the channel's existing read/seen watermark count as new unreads/mentions
        val existingWatermarkMs = existingChannel.lastTimestampEpochMs
        val freshAfterWatermark = if (existingWatermarkMs > 0L && existingChannel.lastMessagePreview.isNotBlank()) {
            newlyInserted.filter { it.timestampEpochMs > existingWatermarkMs }
        } else {
            newlyInserted
        }
        val unreadDelta = if (isCurrentlyViewing) {
            0
        } else if (isHistoryBatch) {
            freshAfterWatermark.count { !it.isMine && it.kind != MessageKind.SYSTEM }.coerceAtMost(9)
        } else {
            freshAfterWatermark.count { !it.isMine && it.kind != MessageKind.SYSTEM }
        }
        val mentionDelta = if (isCurrentlyViewing) {
            0
        } else {
            freshAfterWatermark.count { it.isMention }
        }

        val latestExcerpt = IrcTextFormatter.plainPreview(latest.rawContent).take(100)

        val shouldUpdatePreview = latest.timestampEpochMs >= existingChannel.lastTimestampEpochMs ||
            existingChannel.lastMessagePreview.isBlank()

        val updatedChannel = existingChannel.copy(
            lastMessagePreview = if (shouldUpdatePreview) latestExcerpt else existingChannel.lastMessagePreview,
            lastSenderNick = if (shouldUpdatePreview) latest.senderNick else existingChannel.lastSenderNick,
            lastTimestampEpochMs = maxOf(existingChannel.lastTimestampEpochMs, latest.timestampEpochMs),
            unreadCount = existingChannel.unreadCount + unreadDelta,
            mentionCount = existingChannel.mentionCount + mentionDelta,
            isJoined = existingChannel.isJoined || !isHistoryBatch,
        )
        dao.upsertChannel(updatedChannel)

        if (!isCurrentlyViewing && !isHistoryBatch) {
            val isDirectMessage = updatedChannel.type == ChannelType.DIRECT_MESSAGE.name
            val alerts = freshAfterWatermark.filter { msg ->
                !msg.isMine &&
                    msg.kind != MessageKind.SYSTEM &&
                    (isDirectMessage || msg.isMention)
            }
            if (alerts.isNotEmpty()) {
                val myNick = sessions[server.id]?.config?.nickname ?: server.nickname
                notificationHelper.notifyMessages(
                    channelId = channelId,
                    conversationTitle = updatedChannel.target,
                    serverName = server.name,
                    myNickname = myNick,
                    isDirectMessage = isDirectMessage,
                    newMessages = alerts,
                )
            }
        }
    }

    private suspend fun ensureChannelExists(server: IrcServerConfig, target: String): ChannelEntity {
        val cleanTarget = target.trim()
        val channelId = ChannelSummary.channelId(server.id, cleanTarget)
        return channelMutex.withLock {
            val existing = dao.getChannelOnce(channelId)
            if (existing != null) return@withLock existing
            val isChannel = cleanTarget.startsWith("#") || cleanTarget.startsWith("&")
            val created = ChannelEntity(
                id = channelId,
                serverId = server.id,
                serverName = server.name,
                target = cleanTarget,
                targetNormalized = cleanTarget.lowercase(),
                type = if (isChannel) ChannelType.CHANNEL.name else ChannelType.DIRECT_MESSAGE.name,
                topic = "",
                lastMessagePreview = "",
                lastSenderNick = "",
                lastTimestampEpochMs = System.currentTimeMillis(),
                unreadCount = 0,
                mentionCount = 0,
                memberCount = if (isChannel) 0 else 2,
                isJoined = true,
            )
            dao.insertChannelIgnore(created)
            dao.getChannelOnce(channelId) ?: created
        }
    }

    private suspend fun syncForegroundServiceState() {
        val prefs = preferencesStorage.preferences.first()
        val servers = dao.getServersOnce()
        val states = connectionStates.value
        val activeRealServers = servers.count { srv ->
            val state = states[srv.id]
            val isLive = state is ConnectionState.Connected ||
                state is ConnectionState.Connecting ||
                state is ConnectionState.Authenticating ||
                state is ConnectionState.SyncingHistory
            val wantsKeepAlive = when (prefs.keepAlivePolicy) {
                KeepAlivePolicy.ALWAYS_FOREGROUND -> !srv.isSandboxDemo
                KeepAlivePolicy.SMART_DUAL -> srv.keepAliveForeground && !srv.isSandboxDemo
                KeepAlivePolicy.ON_DEMAND_BOUNCER -> false
            }
            isLive && wantsKeepAlive
        }
        runCatching {
            if (activeRealServers > 0) {
                IrcConnectionForegroundService.startOrUpdate(context, activeRealServers)
            } else {
                IrcConnectionForegroundService.stop(context)
            }
        }
    }

    override fun observeChannelTranslations(
        channelId: String,
        targetLang: String,
    ): Flow<Map<String, MessageTranslationState>> =
        dao.observeChannelTranslations(channelId, targetLang).map { rows ->
            rows.associate { row ->
                row.messageId to MessageTranslationState(
                    status = TranslationStatus.SUCCESS,
                    translatedText = row.translatedText,
                    providerLabel = row.providerLabel,
                    targetLang = row.targetLang,
                    isManual = row.isManual,
                )
            }
        }

    override suspend fun saveMessageTranslation(
        channelId: String,
        messageId: String,
        state: MessageTranslationState,
    ) {
        val translated = state.translatedText?.takeIf { it.isNotBlank() } ?: return
        dao.upsertMessageTranslation(
            MessageTranslationEntity(
                messageId = messageId,
                channelId = channelId,
                targetLang = state.targetLang,
                translatedText = translated,
                providerLabel = state.providerLabel,
                isManual = state.isManual,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
        dao.pruneOldMessageTranslations(keepLimit = 3000)
    }

    override suspend fun deleteMessageTranslation(messageId: String, targetLang: String) {
        dao.deleteMessageTranslation(messageId, targetLang)
    }

    override suspend fun clearAllMessageTranslations() {
        dao.clearAllMessageTranslations()
    }

    override suspend fun recordRecentChannel(channelId: String) {
        val clean = channelId.trim()
        if (clean.isEmpty()) return
        preferencesStorage.update { prefs ->
            val updated = buildList {
                add(clean)
                prefs.recentChannelIds.forEach { existing ->
                    if (existing != clean && size < MAX_RECENT_CHANNELS) {
                        add(existing)
                    }
                }
            }
            if (updated == prefs.recentChannelIds) prefs else prefs.copy(recentChannelIds = updated)
        }
    }

    override suspend fun clearRecentChannels() {
        preferencesStorage.update { prefs ->
            if (prefs.recentChannelIds.isEmpty()) prefs else prefs.copy(recentChannelIds = emptyList())
        }
    }

    private fun splitChannelId(channelId: String): Pair<String, String>? {
        val idx = channelId.indexOf("::")
        if (idx <= 0 || idx >= channelId.length - 2) return null
        return channelId.substring(0, idx) to channelId.substring(idx + 2).lowercase()
    }

    companion object {
        const val DEMO_SERVER_ID = "astat-demo-sandbox"
        private const val MAX_RECENT_CHANNELS = 25
    }
}
