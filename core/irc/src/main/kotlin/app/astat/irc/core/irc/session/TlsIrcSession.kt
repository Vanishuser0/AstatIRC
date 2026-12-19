package app.astat.irc.core.irc.session

import app.astat.irc.core.irc.auth.ScramSha256Authenticator
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.irc.net.HostAddressResolver
import app.astat.irc.core.irc.net.SystemHostAddressResolver
import app.astat.irc.core.irc.protocol.ChanModesSpec
import app.astat.irc.core.irc.protocol.IrcMessageParser
import app.astat.irc.core.irc.protocol.IrcModeParser
import app.astat.irc.core.irc.protocol.PrefixSpec
import app.astat.irc.core.irc.protocol.RawIrcFrame
import app.astat.irc.core.irc.protocol.ZncPlaybackMarker
import app.astat.irc.core.irc.protocol.ZncProtocolHelper
import app.astat.irc.core.model.ChannelDirectoryEntry
import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.ConnectionState
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.ReplyPreview
import app.astat.irc.core.model.SaslMechanism
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.time.ZonedDateTime
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.KeyManager
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlin.math.min
import kotlin.random.Random

class TlsIrcSession(
    override val config: IrcServerConfig,
    private val parentScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val clientCertificateProvider: ClientCertificateProvider = NoOpClientCertificateProvider,
    private val hostAddressResolver: HostAddressResolver = SystemHostAddressResolver,
    private val latestMessageTimestampProvider: suspend () -> Long? = { null },
) : IrcSession {

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _events = MutableSharedFlow<IrcEvent>(extraBufferCapacity = 256)
    override val events: SharedFlow<IrcEvent> = _events.asSharedFlow()

    private val writeMutex = Mutex()
    private val requestedCaps = setOf(
        "cap-notify",
        "sasl",
        "message-tags",
        "server-time",
        "znc.in/server-time-iso",
        "batch",
        "znc.in/batch",
        "echo-message",
        "labeled-response",
        "chathistory",
        "draft/chathistory",
        "away-notify",
        "account-notify",
        "chghost",
        "draft/read-marker",
        "multi-prefix",
        "znc.in/playback",
        "znc.in/self-message",
        "soju.im/bouncer-networks",
    )

    private var connectionJob: Job? = null
    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private var manualDisconnect = false

    private var currentNick: String = config.nickname
    private var triedAltNick = false
    private val availableCaps = linkedSetOf<String>()
    private val enabledCaps = linkedSetOf<String>()
    private var capNegotiating = false
    private var saslInProgress = false
    private var scramAuth: ScramSha256Authenticator? = null
    private var scramStep = 0
    private var registered = false
    private var negotiatedServerName: String? = null
    private var channelTypes: String = "#&"
    private var prefixSpec: PrefixSpec = PrefixSpec.DEFAULT
    private var chanModesSpec: ChanModesSpec = ChanModesSpec.DEFAULT
    private val channelSimpleModes = ConcurrentHashMap<String, MutableSet<Char>>()
    private var pingSentAtMs = 0L
    private var lastLatencyMs: Int? = null

    private val namesBuffer = ConcurrentHashMap<String, MutableList<ChannelMember>>()
    private val channelListBuffer = mutableListOf<ChannelDirectoryEntry>()
    private val whoisBuffers = ConcurrentHashMap<String, MutableList<String>>()
    private val activeBatches = ConcurrentHashMap<String, BatchAccumulator>()
    private val implicitPlaybackBuffers = ConcurrentHashMap<String, MutableList<ChatMessage>>()
    private var lastTypingSentMs = 0L
    private var registeredAtEpochMs = 0L

    override suspend fun connect() {
        if (connectionJob?.isActive == true) return
        manualDisconnect = false
        connectionJob = parentScope.launch(Dispatchers.IO) {
            var attempt = 0
            while (isActive && !manualDisconnect) {
                try {
                    runSessionLoop()
                    if (manualDisconnect) break
                    attempt++
                    val baseDelay = min(30_000L, 1_500L shl min(attempt - 1, 4))
                    val delayMs = baseDelay + Random.nextLong(200L, 800L)
                    emitLog("!! Connection closed by remote host")
                    updateState(ConnectionState.Reconnecting(attempt, delayMs, "Connection closed"))
                    delay(delayMs)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    if (manualDisconnect) break
                    val errDetail = t.message?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
                    emitLog("!! Error: $errDetail")
                    attempt++
                    val baseDelay = min(30_000L, 1_500L shl min(attempt - 1, 4))
                    val delayMs = baseDelay + Random.nextLong(200L, 900L)
                    updateState(
                        ConnectionState.Reconnecting(
                            attempt = attempt,
                            nextDelayMs = delayMs,
                            lastError = errDetail,
                        ),
                    )
                    delay(delayMs)
                } finally {
                    closeSocketQuietly()
                }
            }
            if (manualDisconnect) {
                updateState(ConnectionState.Disconnected)
            }
        }
    }

    override suspend fun disconnect() {
        manualDisconnect = true
        withContext(Dispatchers.IO) {
            runCatching { sendRaw("QUIT :AstatIRC signing off") }
            closeSocketQuietly()
        }
        connectionJob?.cancel()
        connectionJob = null
        updateState(ConnectionState.Disconnected)
    }

    override suspend fun joinChannel(channel: String, key: String?) {
        val normalized = ChannelSummary.normalizeChannelName(channel)
        if (normalized.isEmpty()) return
        val cmd = if (key.isNullOrBlank()) "JOIN $normalized" else "JOIN $normalized ${key.trim()}"
        sendRaw(cmd)
    }

    override suspend fun partChannel(channel: String, reason: String?) {
        if (reason.isNullOrBlank()) {
            sendRaw("PART $channel")
        } else {
            sendRaw("PART $channel :$reason")
        }
    }

    override suspend fun sendMessage(target: String, text: String, replyToMsgId: String?) {
        val clean = text.trimEnd('\r', '\n')
        if (clean.isEmpty()) return
        val tags = buildMap {
            if (!replyToMsgId.isNullOrBlank() && "message-tags" in enabledCaps) {
                put("+draft/reply", replyToMsgId)
            }
        }
        val tagPrefix = if (tags.isNotEmpty()) "${IrcMessageParser.formatTags(tags)} " else ""
        for (line in clean.lines()) {
            if (line.isBlank()) continue
            sendRaw("${tagPrefix}PRIVMSG $target :$line")
            if ("echo-message" !in enabledCaps) {
                emitLocalMessage(target, line, MessageKind.CHAT, replyToMsgId)
            }
        }
    }

    override suspend fun sendAction(target: String, actionText: String) {
        val clean = actionText.trim().replace("\r", "").replace("\n", " ")
        if (clean.isEmpty()) return
        sendRaw("PRIVMSG $target :\u0001ACTION $clean\u0001")
        if ("echo-message" !in enabledCaps) {
            emitLocalMessage(target, clean, MessageKind.ACTION, null)
        }
    }

    override suspend fun sendNotice(target: String, text: String) {
        val clean = text.trimEnd('\r', '\n')
        if (clean.isEmpty()) return
        for (line in clean.lines()) {
            if (line.isBlank()) continue
            sendRaw("NOTICE $target :$line")
            if ("echo-message" !in enabledCaps) {
                emitLocalMessage(target, line, MessageKind.NOTICE, null)
            }
        }
    }

    private suspend fun emitLocalMessage(
        target: String,
        content: String,
        kind: MessageKind,
        replyToMsgId: String?,
    ) {
        val now = System.currentTimeMillis()
        val parsed = IrcTextFormatter.format(content)
        val localMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            serverId = config.id,
            target = target,
            msgId = "local-${UUID.randomUUID()}",
            senderNick = currentNick,
            senderColorSeed = IrcTextFormatter.nickColorSeed(currentNick),
            timestampEpochMs = now,
            rawContent = content,
            formattedSpans = parsed.spans,
            mediaAttachments = parsed.mediaAttachments,
            replyTo = replyToMsgId?.let { ReplyPreview(it, "", "") },
            kind = kind,
            isMine = true,
            isMention = false,
        )
        _events.emit(IrcEvent.MessageReceived(config.id, localMsg))
    }

    override suspend fun sendReaction(
        target: String,
        targetMsgId: String,
        emoji: String,
        remove: Boolean,
    ) {
        if ("message-tags" in enabledCaps) {
            val tagKey = if (remove) "+draft/unreact" else "+draft/react"
            val tags = IrcMessageParser.formatTags(
                mapOf(
                    tagKey to emoji,
                    "+draft/reply" to targetMsgId,
                ),
            )
            sendRaw("$tags TAGMSG $target")
        }
        if ("echo-message" !in enabledCaps || "message-tags" !in enabledCaps) {
            _events.emit(
                IrcEvent.ReactionUpdated(
                    serverId = config.id,
                    target = target,
                    targetMsgId = targetMsgId,
                    emoji = emoji,
                    senderNick = currentNick,
                    removed = remove,
                ),
            )
        }
    }

    override suspend fun sendTyping(target: String, active: Boolean) {
        if ("message-tags" in enabledCaps) {
            val now = System.currentTimeMillis()
            if (!active || now - lastTypingSentMs >= 3_000L) {
                lastTypingSentMs = now
                val state = if (active) "active" else "done"
                val tags = IrcMessageParser.formatTags(mapOf("+typing" to state))
                sendRaw("$tags TAGMSG $target")
            }
        }
    }

    override suspend fun changeNick(newNick: String) {
        val clean = newNick.trim().substringBefore(' ')
        if (clean.isEmpty()) return
        sendRaw("NICK $clean")
    }

    override suspend fun requestWhois(nick: String) {
        val clean = nick.trim().substringBefore(' ')
        if (clean.isEmpty()) return
        sendRaw("WHOIS $clean")
    }

    override suspend fun setTopic(channel: String, topic: String?) {
        if (topic.isNullOrBlank()) {
            sendRaw("TOPIC $channel")
        } else {
            sendRaw("TOPIC $channel :${topic.replace("\r", "").replace("\n", " ")}")
        }
    }

    override suspend fun kickUser(channel: String, nick: String, reason: String?) {
        val cleanNick = nick.trim().substringBefore(' ')
        if (cleanNick.isEmpty()) return
        if (reason.isNullOrBlank()) {
            sendRaw("KICK $channel $cleanNick")
        } else {
            sendRaw("KICK $channel $cleanNick :${reason.replace("\r", "").replace("\n", " ")}")
        }
    }

    override suspend fun setAway(reason: String?) {
        if (reason.isNullOrBlank()) {
            sendRaw("AWAY")
        } else {
            sendRaw("AWAY :${reason.replace("\r", "").replace("\n", " ")}")
        }
    }

    override suspend fun sendRawLine(raw: String) {
        val clean = raw.replace("\r", "").replace("\n", "").trim()
        if (clean.isEmpty()) return
        sendRaw(clean)
        emitLog("-> [RAW] $clean")
    }

    override suspend fun markRead(target: String, timestampIso: String?) {
        if ("draft/read-marker" !in enabledCaps) return
        if (timestampIso.isNullOrBlank()) {
            sendRaw("MARKREAD $target")
        } else {
            sendRaw("MARKREAD $target timestamp=$timestampIso")
        }
    }

    override suspend fun requestChatHistory(target: String, afterIsoTimestamp: String?, limit: Int) {
        if ("draft/chathistory" !in enabledCaps && "chathistory" !in enabledCaps) return
        if (afterIsoTimestamp.isNullOrBlank()) {
            sendRaw("CHATHISTORY LATEST $target * $limit")
        } else {
            sendRaw("CHATHISTORY AFTER $target timestamp=$afterIsoTimestamp $limit")
        }
    }

    override suspend fun requestChatHistoryBefore(target: String, beforeIsoTimestamp: String, limit: Int) {
        if ("draft/chathistory" !in enabledCaps && "chathistory" !in enabledCaps) return
        sendRaw("CHATHISTORY BEFORE $target timestamp=$beforeIsoTimestamp $limit")
    }

    override suspend fun requestZncPlayback(target: String, fromEpochMs: Long?, toEpochMs: Long?) {
        if ("znc.in/playback" !in enabledCaps) return
        val fromStr = ZncProtocolHelper.formatPlaybackFromSeconds(fromEpochMs)
        val cmd = if (toEpochMs != null && toEpochMs > 0L) {
            "PRIVMSG *playback :PLAY $target $fromStr ${ZncProtocolHelper.formatPlaybackToSeconds(toEpochMs)}"
        } else {
            "PRIVMSG *playback :PLAY $target $fromStr"
        }
        sendRaw(cmd)
        emitLog("-> ZNC playback request: $target from=$fromStr")
    }

    override suspend fun requestChannelList() {
        channelListBuffer.clear()
        sendRaw("LIST")
    }

    private suspend fun runSessionLoop() {
        resetSessionState()
        updateState(ConnectionState.Connecting)
        emitLog("-> Connecting to ${config.host}:${config.port} (TLS=${config.useTls})")

        val sock = createSocket()
        socket = sock
        writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8))
        val reader = BufferedReader(InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8))

        capNegotiating = true
        sendRaw("CAP LS 302")
        if (config.serverPassword.isNotBlank()) {
            sendRaw("PASS :${config.serverPassword}", redactInLog = true)
        }
        sendRaw("NICK $currentNick")
        sendRaw("USER ${config.username.ifBlank { currentNick }} 0 * :${config.realname.ifBlank { currentNick }}")

        var awaitingPong = false
        while (!manualDisconnect) {
            val line = try {
                reader.readLine()
            } catch (_: SocketTimeoutException) {
                if (awaitingPong) {
                    throw IllegalStateException("PING timeout (no response from server)")
                }
                awaitingPong = true
                pingSentAtMs = System.currentTimeMillis()
                sendRaw("PING :astat-keepalive")
                continue
            } ?: break

            awaitingPong = false
            val frame = IrcMessageParser.parse(line) ?: continue
            handleFrame(frame)
        }
    }

    private suspend fun createSocket(): Socket {
        val orderedAddresses = hostAddressResolver.resolve(config.host)
        if (orderedAddresses.isEmpty()) {
            throw IllegalStateException("DNS returned no addresses for ${config.host}")
        }

        val sslFactory = if (config.useTls) {
            val keyManagers = config.clientCertAlias
                .takeIf { it.isNotBlank() }
                ?.let { alias ->
                    runCatching { clientCertificateProvider.keyManagersForAlias(alias) }
                        .onFailure { emitLog("!! Failed loading client cert '$alias': ${it.message}") }
                        .getOrNull()
                }
            if (keyManagers != null) {
                emitLog("-> Using client TLS certificate alias: ${config.clientCertAlias}")
            }
            if (config.acceptInvalidCerts || keyManagers != null) {
                createCustomSslFactory(keyManagers = keyManagers, trustAll = config.acceptInvalidCerts)
            } else {
                SSLSocketFactory.getDefault() as SSLSocketFactory
            }
        } else {
            null
        }

        var lastError: Throwable? = null
        for (addr in orderedAddresses) {
            val hostIp = addr.hostAddress ?: config.host
            emitLog("-> Trying $hostIp:${config.port}...")
            var candidate: Socket? = null
            try {
                candidate = if (sslFactory != null) {
                    val ssl = sslFactory.createSocket() as SSLSocket
                    if (!isIpLiteral(config.host)) {
                        val params = ssl.sslParameters
                        params.serverNames = listOf(SNIHostName(config.host))
                        ssl.sslParameters = params
                    }
                    ssl.connect(InetSocketAddress(addr, config.port), 5_500)
                    ssl.startHandshake()
                    ssl
                } else {
                    Socket().apply {
                        connect(InetSocketAddress(addr, config.port), 5_500)
                    }
                }
                candidate.soTimeout = 90_000
                emitLog("<- TCP/TLS connected via $hostIp")
                return candidate
            } catch (t: Throwable) {
                runCatching { candidate?.close() }
                if (t is CancellationException) throw t
                lastError = t
                emitLog("!! $hostIp failed: ${t.message ?: t::class.java.simpleName}")
            }
        }
        throw lastError ?: IllegalStateException("Unable to connect to ${config.host}:${config.port}")
    }

    private fun createCustomSslFactory(
        keyManagers: Array<KeyManager>?,
        trustAll: Boolean,
    ): SSLSocketFactory {
        val trustManagers: Array<TrustManager>? = if (trustAll) {
            arrayOf(
                object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
                },
            )
        } else {
            null
        }
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(keyManagers, trustManagers, SecureRandom())
        return sslContext.socketFactory
    }

    private fun isIpLiteral(host: String): Boolean {
        val h = host.trim()
        if (':' in h) return true // IPv6 literal
        val parts = h.split('.')
        return parts.size == 4 && parts.all { p -> p.toIntOrNull()?.let { it in 0..255 } == true }
    }

    private suspend fun handleFrame(frame: RawIrcFrame) {
        when (frame.command) {
            "PING" -> {
                val token = frame.trailingOrNull() ?: ""
                sendRaw("PONG :$token")
            }
            "PONG" -> {
                if (pingSentAtMs > 0L) {
                    lastLatencyMs = (System.currentTimeMillis() - pingSentAtMs).toInt().coerceAtLeast(1)
                    pingSentAtMs = 0L
                    if (registered) {
                        updateState(
                            ConnectionState.Connected(
                                serverName = config.name,
                                activeCapabilities = enabledCaps.toImmutableSet(),
                                latencyMs = lastLatencyMs,
                            ),
                        )
                    }
                }
            }
            "CAP" -> handleCap(frame)
            "AUTHENTICATE" -> handleAuthenticate(frame)
            "421", "451" -> {
                // Legacy server doesn't support CAP or requests registration directly
                val failedCmd = frame.params.getOrNull(1)
                if (capNegotiating && (failedCmd.equals("CAP", ignoreCase = true) || frame.command == "451")) {
                    capNegotiating = false
                    emitLog("<- Server does not support CAP (${frame.command}), continuing registration")
                }
            }
            "464" -> {
                val reason = frame.trailingOrNull() ?: "Password incorrect"
                emitLog("!! 464 $reason")
                updateState(ConnectionState.Error(reason))
            }
            "903", "907" -> {
                saslInProgress = false
                scramAuth = null
                scramStep = 0
                emitLog("<- SASL authentication succeeded (${frame.command})")
                if (capNegotiating) {
                    sendRaw("CAP END")
                    capNegotiating = false
                }
            }
            "904", "905", "906" -> {
                saslInProgress = false
                scramAuth = null
                scramStep = 0
                val errMsg = frame.trailingOrNull() ?: "SASL authentication failed (${frame.command})"
                emitLog("!! $errMsg")
                if (capNegotiating) {
                    sendRaw("CAP END")
                    capNegotiating = false
                }
                updateState(ConnectionState.Error(errMsg))
            }
            "001" -> {
                registered = true
                registeredAtEpochMs = System.currentTimeMillis()
                capNegotiating = false
                currentNick = frame.params.firstOrNull() ?: currentNick
                val serverName = frame.prefix?.raw ?: config.host
                emitLog("<- 001 Registered as $currentNick on $serverName")
                updateState(
                    ConnectionState.Connected(
                        serverName = serverName,
                        activeCapabilities = enabledCaps.toImmutableSet(),
                        latencyMs = lastLatencyMs,
                    ),
                )
                if (config.saslMechanism == SaslMechanism.NICKSERV && config.saslPassword.isNotBlank()) {
                    sendRaw("PRIVMSG NickServ :IDENTIFY ${config.saslPassword}", redactInLog = true)
                }
                if ("znc.in/playback" in enabledCaps) {
                    val lastKnownMs = runCatching { latestMessageTimestampProvider() }.getOrNull()
                    requestZncPlayback(target = "*", fromEpochMs = lastKnownMs)
                }
                for (ch in config.autoJoinChannels.distinctBy { it.lowercase() }) {
                    joinChannel(ch)
                }
            }
            "002", "003", "004" -> {
                emitLog("<- ${formatNumericText(frame)}")
            }
            "005" -> {
                handleISupport(frame)
            }
            "251", "252", "253", "254", "255", "265", "266" -> {
                emitLog("<- ${formatNumericText(frame)}")
            }
            "311" -> {
                val targetNick = frame.params.getOrNull(1) ?: return
                val user = frame.params.getOrNull(2).orEmpty()
                val host = frame.params.getOrNull(3).orEmpty()
                val real = frame.trailingOrNull().orEmpty()
                val line = "$targetNick ($user@$host): $real"
                whoisBuffers[targetNick.lowercase()] = mutableListOf(line)
                emitLog("<- [311] $line")
            }
            "312", "313", "317", "319", "330", "671", "307" -> {
                val targetNick = frame.params.getOrNull(1).orEmpty()
                val detail = frame.params.drop(2).joinToString(" ")
                if (targetNick.isNotBlank() && detail.isNotBlank()) {
                    whoisBuffers.getOrPut(targetNick.lowercase()) { mutableListOf() }.add(detail)
                }
                emitLog("<- [${frame.command}] ${formatNumericText(frame)}")
            }
            "318" -> {
                val targetNick = frame.params.getOrNull(1).orEmpty()
                val lines = whoisBuffers.remove(targetNick.lowercase())
                if (!lines.isNullOrEmpty()) {
                    _events.emit(
                        IrcEvent.WhoisResultReceived(
                            serverId = config.id,
                            nick = targetNick,
                            summary = lines.joinToString(" · "),
                        ),
                    )
                }
                emitLog("<- [318] ${formatNumericText(frame)}")
            }
            "301", "305", "306" -> {
                emitLog("<- [${frame.command}] ${formatNumericText(frame)}")
            }
            "375" -> {
                emitLog("<- --- Server MOTD ---")
            }
            "372" -> {
                val line = IrcTextFormatter.stripFormatting(formatNumericText(frame)).removePrefix("- ")
                emitLog("<- [MOTD] $line")
            }
            "376" -> {
                emitLog("<- --- End of MOTD ---")
            }
            "422" -> {
                emitLog("<- No MOTD configured")
            }
            "396" -> {
                emitLog("<- Host hidden: ${formatNumericText(frame)}")
            }
            "433" -> {
                if (!registered) {
                    currentNick = if (!triedAltNick && config.altNickname.isNotBlank()) {
                        triedAltNick = true
                        config.altNickname
                    } else {
                        "${currentNick}_"
                    }
                    emitLog("!! Nick in use, trying $currentNick")
                    sendRaw("NICK $currentNick")
                } else {
                    emitLog("!! Nick already in use: ${formatNumericText(frame)}")
                }
            }
            "BATCH" -> handleBatch(frame)
            "PRIVMSG", "NOTICE" -> handleChatOrNotice(frame)
            "TAGMSG" -> handleTagMsg(frame)
            "331" -> {
                val channel = frame.params.getOrNull(1) ?: return
                _events.emit(IrcEvent.TopicChanged(config.id, channel, ""))
                emitLog("<- No topic set in $channel")
            }
            "332" -> {
                val channel = frame.params.getOrNull(1) ?: return
                val topic = frame.params.getOrNull(2).orEmpty()
                _events.emit(IrcEvent.TopicChanged(config.id, channel, topic))
            }
            "333" -> {
                val channel = frame.params.getOrNull(1) ?: return
                val setter = frame.params.getOrNull(2).orEmpty()
                emitLog("<- Topic in $channel set by $setter")
            }
            "TOPIC" -> {
                val channel = frame.params.getOrNull(0) ?: return
                val topic = frame.params.getOrNull(1).orEmpty()
                _events.emit(IrcEvent.TopicChanged(config.id, channel, topic))
                val nick = frame.prefix?.nick ?: return
                emitSystemNotice(channel, "$nick changed the topic to: $topic", frame)
            }
            "353" -> {
                val channel = frame.params.getOrNull(2) ?: return
                val namesRaw = frame.params.getOrNull(3).orEmpty()
                val list = namesBuffer.getOrPut(channel) { mutableListOf() }
                for (token in namesRaw.split(' ')) {
                    if (token.isNotBlank()) {
                        list += parseMemberToken(token)
                    }
                }
            }
            "366" -> {
                val channel = frame.params.getOrNull(1) ?: return
                val members = namesBuffer.remove(channel)
                    .orEmpty()
                    .groupBy { it.nick.lowercase() }
                    .values
                    .map { variants -> variants.minBy { it.rolePriority } }
                    .sortedWith(compareBy<ChannelMember> { it.rolePriority }.thenBy { it.nick.lowercase() })
                _events.emit(IrcEvent.MembersSnapshot(config.id, channel, members))
            }
            "321" -> {
                channelListBuffer.clear()
            }
            "322" -> {
                val channel = frame.params.getOrNull(1) ?: return
                val count = frame.params.getOrNull(2)?.toIntOrNull() ?: 0
                val topic = frame.params.getOrNull(3).orEmpty()
                val entry = ChannelDirectoryEntry(
                    serverId = config.id,
                    serverName = config.name,
                    channelName = channel,
                    memberCount = count,
                    topic = topic,
                    isJoined = false,
                )
                val existingIdx = channelListBuffer.indexOfFirst { it.channelName.equals(channel, ignoreCase = true) }
                if (existingIdx >= 0) {
                    channelListBuffer[existingIdx] = entry
                } else {
                    channelListBuffer += entry
                }
            }
            "323" -> {
                _events.emit(IrcEvent.ChannelDirectoryUpdated(config.id, channelListBuffer.toList()))
                channelListBuffer.clear()
            }
            "324" -> {
                val channel = frame.params.getOrNull(1) ?: return
                val modeParams = frame.params.drop(2)
                val parsed = IrcModeParser.parseChannelModes(modeParams, prefixSpec, chanModesSpec)
                val modeSet = linkedSetOf<Char>().apply {
                    addAll(parsed.addedSimpleModes)
                }
                channelSimpleModes[channel.lowercase()] = modeSet
                val activeModesStr = if (modeSet.isEmpty()) "" else "+${modeSet.sorted().joinToString("")}"
                emitLog("<- Mode for $channel: ${modeParams.joinToString(" ")}")
                _events.emit(
                    IrcEvent.ChannelModeStateUpdated(
                        serverId = config.id,
                        target = channel,
                        activeModes = activeModesStr,
                        isTopicProtected = 't' in modeSet,
                    ),
                )
            }
            "JOIN" -> {
                val nick = frame.prefix?.nick ?: return
                val channel = frame.params.firstOrNull() ?: return
                if (nick.equals(currentNick, ignoreCase = true)) {
                    emitLog("<- Joined $channel")
                    _events.emit(IrcEvent.SelfJoinedChannel(config.id, channel))
                    sendRaw("MODE $channel")
                }
                _events.emit(
                    IrcEvent.MemberJoined(
                        serverId = config.id,
                        target = channel,
                        member = ChannelMember(nick = nick, accountName = frame.accountTag),
                    ),
                )
                if (nick.equals(currentNick, ignoreCase = true) &&
                    ("draft/chathistory" in enabledCaps || "chathistory" in enabledCaps)
                ) {
                    requestChatHistory(channel, limit = 60)
                }
            }
            "PART" -> {
                val nick = frame.prefix?.nick ?: return
                val channel = frame.params.firstOrNull() ?: return
                if (nick.equals(currentNick, ignoreCase = true)) {
                    _events.emit(IrcEvent.SelfPartedChannel(config.id, channel))
                } else {
                    _events.emit(IrcEvent.MemberParted(config.id, channel, nick))
                }
            }
            "QUIT" -> {
                val nick = frame.prefix?.nick ?: return
                val reason = frame.trailingOrNull().orEmpty()
                _events.emit(IrcEvent.UserQuit(config.id, nick, reason))
            }
            "NICK" -> {
                val oldNick = frame.prefix?.nick ?: return
                val newNick = frame.params.firstOrNull()?.takeIf { it.isNotBlank() } ?: return
                if (oldNick.equals(currentNick, ignoreCase = true)) {
                    currentNick = newNick
                    emitLog("<- Your nickname is now $newNick")
                    _events.emit(IrcEvent.SelfNickChanged(config.id, newNick))
                }
                _events.emit(IrcEvent.UserNickChanged(config.id, oldNick, newNick))
            }
            "KICK" -> {
                val kicker = frame.prefix?.nick ?: config.host
                val channel = frame.params.getOrNull(0) ?: return
                val targetNick = frame.params.getOrNull(1) ?: return
                val reason = frame.params.getOrNull(2).orEmpty()
                if (targetNick.equals(currentNick, ignoreCase = true)) {
                    _events.emit(IrcEvent.SelfPartedChannel(config.id, channel))
                } else {
                    _events.emit(IrcEvent.MemberParted(config.id, channel, targetNick))
                }
                val suffix = if (reason.isNotBlank()) " ($reason)" else ""
                emitLog("!! $targetNick was kicked from $channel by $kicker$suffix")
                emitSystemNotice(channel, "$targetNick was kicked by $kicker$suffix", frame)
            }
            "AWAY" -> {
                val nick = frame.prefix?.nick ?: return
                val reason = frame.params.firstOrNull()
                _events.emit(IrcEvent.MemberAwayChanged(config.id, nick, !reason.isNullOrBlank()))
            }
            "ACCOUNT" -> {
                val nick = frame.prefix?.nick ?: return
                val acct = frame.params.firstOrNull()?.takeUnless { it == "*" }
                _events.emit(IrcEvent.MemberAccountChanged(config.id, nick, acct))
            }
            "CHGHOST" -> {
                val nick = frame.prefix?.nick ?: return
                emitLog("<- Host updated for $nick: ${frame.params.joinToString("@")}")
            }
            "MODE" -> {
                val target = frame.params.getOrNull(0) ?: return
                val modeParams = frame.params.drop(1)
                val modes = modeParams.joinToString(" ")
                val setter = frame.prefix?.nick ?: config.host
                emitLog("<- MODE $target $modes (by $setter)")
                if (isChannelTarget(target) && modes.isNotBlank()) {
                    val parsed = IrcModeParser.parseChannelModes(modeParams, prefixSpec, chanModesSpec)
                    if (parsed.addedSimpleModes.isNotEmpty() || parsed.removedSimpleModes.isNotEmpty()) {
                        val modeSet = channelSimpleModes.getOrPut(target.lowercase()) {
                            linkedSetOf('n', 't')
                        }
                        modeSet.addAll(parsed.addedSimpleModes)
                        modeSet.removeAll(parsed.removedSimpleModes)
                        val activeModesStr = if (modeSet.isEmpty()) "" else "+${modeSet.sorted().joinToString("")}"
                        _events.emit(
                            IrcEvent.ChannelModeStateUpdated(
                                serverId = config.id,
                                target = target,
                                activeModes = activeModesStr,
                                isTopicProtected = 't' in modeSet,
                            ),
                        )
                    }
                    if (parsed.memberChanges.isNotEmpty()) {
                        _events.emit(
                            IrcEvent.MemberModesChanged(
                                serverId = config.id,
                                target = target,
                                changes = parsed.memberChanges,
                            ),
                        )
                    }
                    emitSystemNotice(target, "$setter set mode $modes", frame)
                }
            }
            "INVITE" -> {
                val inviter = frame.prefix?.nick ?: config.host
                val target = frame.params.getOrNull(0).orEmpty()
                val channel = frame.params.getOrNull(1).orEmpty()
                emitLog("<- $inviter invited $target to $channel")
            }
            "401", "403", "404", "405", "432", "442", "471", "473", "474", "475", "477", "482" -> {
                val targetParam = frame.params.getOrNull(1)
                val detail = formatNumericText(frame)
                emitLog("!! [${frame.command}] $detail")
                if (!targetParam.isNullOrBlank() && isChannelTarget(targetParam)) {
                    emitSystemNotice(targetParam, "[${frame.command}] $detail", frame)
                }
            }
            "ERROR" -> {
                val reason = frame.trailingOrNull() ?: "Connection error"
                emitLog("!! ERROR: $reason")
                updateState(ConnectionState.Error(reason))
            }
            else -> {
                if (frame.command.length == 3 && frame.command.all(Char::isDigit)) {
                    emitLog("<- [${frame.command}] ${formatNumericText(frame)}")
                }
            }
        }
    }

    private suspend fun handleCap(frame: RawIrcFrame) {
        val subCommand = frame.params.getOrNull(1)?.uppercase() ?: return
        when (subCommand) {
            "LS" -> {
                val isMultiLine = frame.params.getOrNull(2) == "*"
                val capsRaw = frame.params.lastOrNull().orEmpty()
                capsRaw.split(' ').filter { it.isNotBlank() }.forEach { token ->
                    val name = token.substringBefore('=')
                    availableCaps += name
                }
                if (!isMultiLine) {
                    val toRequest = availableCaps.filter { it in requestedCaps }
                    emitLog("<- CAP LS: ${availableCaps.size} available, requesting ${toRequest.size}")
                    if (toRequest.isNotEmpty()) {
                        sendRaw("CAP REQ :${toRequest.joinToString(" ")}")
                    } else {
                        sendRaw("CAP END")
                        capNegotiating = false
                    }
                }
            }
            "ACK" -> {
                val acked = frame.params.lastOrNull().orEmpty()
                    .split(' ')
                    .filter { it.isNotBlank() }
                enabledCaps.addAll(acked)
                emitLog("<- CAP ACK: ${enabledCaps.joinToString(" ")}")
                val shouldSasl = "sasl" in enabledCaps && (
                    config.saslMechanism == SaslMechanism.PLAIN ||
                        config.saslMechanism == SaslMechanism.SCRAM_SHA_256 ||
                        config.saslMechanism == SaslMechanism.EXTERNAL
                    )
                if (shouldSasl) {
                    saslInProgress = true
                    scramAuth = null
                    scramStep = 0
                    updateState(ConnectionState.Authenticating)
                    val mech = when (config.saslMechanism) {
                        SaslMechanism.EXTERNAL -> "EXTERNAL"
                        SaslMechanism.SCRAM_SHA_256 -> "SCRAM-SHA-256"
                        else -> "PLAIN"
                    }
                    sendRaw("AUTHENTICATE $mech")
                } else {
                    sendRaw("CAP END")
                    capNegotiating = false
                }
            }
            "NAK" -> {
                emitLog("<- CAP NAK, closing CAP negotiation")
                sendRaw("CAP END")
                capNegotiating = false
            }
            "NEW" -> {
                val caps = frame.params.lastOrNull().orEmpty()
                    .split(' ')
                    .map { it.substringBefore('=') }
                    .filter { it in requestedCaps }
                if (caps.isNotEmpty()) {
                    sendRaw("CAP REQ :${caps.joinToString(" ")}")
                }
            }
        }
    }

    private suspend fun handleAuthenticate(frame: RawIrcFrame) {
        if (!saslInProgress) return
        val param = frame.params.firstOrNull() ?: return
        if (config.saslMechanism == SaslMechanism.SCRAM_SHA_256) {
            runCatching {
                when (scramStep) {
                    0 -> if (param == "+") {
                        val authUser = config.saslUsername.ifBlank { currentNick }
                        val auth = ScramSha256Authenticator(authUser, config.saslPassword)
                        scramAuth = auth
                        scramStep = 1
                        sendChunkedAuthenticate(auth.buildClientFirstMessage().toByteArray(StandardCharsets.UTF_8))
                    }
                    1 -> {
                        val serverFirst = String(Base64.getDecoder().decode(param), StandardCharsets.UTF_8)
                        val clientFinal = scramAuth?.processServerFirstAndBuildClientFinal(serverFirst)
                            ?: error("SCRAM authenticator not initialized")
                        scramStep = 2
                        sendChunkedAuthenticate(clientFinal.toByteArray(StandardCharsets.UTF_8))
                    }
                    2 -> {
                        if (param != "+") {
                            val serverFinal = String(Base64.getDecoder().decode(param), StandardCharsets.UTF_8)
                            if (scramAuth?.verifyServerFinal(serverFinal) != true) {
                                error("SCRAM server signature verification failed")
                            }
                        }
                        scramStep = 3
                        sendRaw("AUTHENTICATE +")
                    }
                }
            }.onFailure { err ->
                emitLog("!! SCRAM-SHA-256 failed: ${err.message ?: err::class.java.simpleName}")
                scramAuth = null
                scramStep = 0
                sendRaw("AUTHENTICATE *")
            }
            return
        }

        if (param != "+") return
        if (config.saslMechanism == SaslMechanism.EXTERNAL) {
            sendRaw("AUTHENTICATE +")
            return
        }
        val authUser = config.saslUsername.ifBlank { currentNick }
        val payload = "\u0000$authUser\u0000${config.saslPassword}"
        sendChunkedAuthenticate(payload.toByteArray(StandardCharsets.UTF_8))
    }

    private suspend fun sendChunkedAuthenticate(payloadBytes: ByteArray) {
        val encoded = Base64.getEncoder().encodeToString(payloadBytes)
        if (encoded.isEmpty()) {
            sendRaw("AUTHENTICATE +")
            return
        }
        var offset = 0
        while (offset < encoded.length) {
            val end = min(offset + 400, encoded.length)
            sendRaw("AUTHENTICATE ${encoded.substring(offset, end)}", redactInLog = true)
            offset = end
        }
        if (encoded.length % 400 == 0) {
            sendRaw("AUTHENTICATE +")
        }
    }

    private suspend fun handleBatch(frame: RawIrcFrame) {
        val ref = frame.params.firstOrNull() ?: return
        if (ref.startsWith("+")) {
            val batchId = ref.substring(1)
            val type = frame.params.getOrNull(1).orEmpty()
            val target = frame.params.getOrNull(2).orEmpty()
            activeBatches[batchId] = BatchAccumulator(type = type, target = target)
            if (ZncProtocolHelper.isPlaybackBatchType(type)) {
                updateState(ConnectionState.SyncingHistory)
            }
        } else if (ref.startsWith("-")) {
            val batchId = ref.substring(1)
            val batch = activeBatches.remove(batchId) ?: return
            if (batch.messages.isNotEmpty()) {
                val grouped = if (batch.target.isNotBlank()) {
                    mapOf(batch.target to batch.messages)
                } else {
                    batch.messages.groupBy { it.target }
                }
                for ((groupTarget, msgs) in grouped) {
                    _events.emit(
                        IrcEvent.HistoryBatchReceived(
                            serverId = config.id,
                            target = groupTarget,
                            messages = msgs.sortedBy { it.timestampEpochMs },
                        ),
                    )
                }
            }
            if (activeBatches.isEmpty() && registered) {
                updateState(
                    ConnectionState.Connected(
                        serverName = config.name,
                        activeCapabilities = enabledCaps.toImmutableSet(),
                        latencyMs = lastLatencyMs,
                    ),
                )
            }
        }
    }

    private suspend fun handleChatOrNotice(frame: RawIrcFrame) {
        val rawTarget = frame.params.getOrNull(0) ?: return
        val rawText = frame.params.getOrNull(1) ?: return
        val senderNick = frame.prefix?.nick ?: config.host
        val isMine = senderNick.equals(currentNick, ignoreCase = true)
        val target = if (rawTarget.equals(currentNick, ignoreCase = true)) senderNick else rawTarget

        if (rawText.startsWith("\u0001") && rawText.endsWith("\u0001") && rawText.length >= 2) {
            val inner = rawText.substring(1, rawText.length - 1)
            val ctcpCmd = inner.substringBefore(' ').uppercase()
            val ctcpArg = inner.substringAfter(' ', "")
            if (ctcpCmd != "ACTION") {
                if (frame.command == "PRIVMSG") {
                    when (ctcpCmd) {
                        "VERSION" -> {
                            sendRaw("NOTICE $senderNick :\u0001VERSION AstatIRC Android\u0001")
                            emitLog("<- CTCP VERSION from $senderNick")
                        }
                        "PING" -> {
                            sendRaw("NOTICE $senderNick :\u0001PING $ctcpArg\u0001")
                            emitLog("<- CTCP PING from $senderNick")
                        }
                        "TIME" -> {
                            sendRaw("NOTICE $senderNick :\u0001TIME ${ZonedDateTime.now()}\u0001")
                            emitLog("<- CTCP TIME from $senderNick")
                        }
                        else -> emitLog("<- CTCP $ctcpCmd from $senderNick")
                    }
                } else {
                    emitLog("<- CTCP REPLY [$senderNick] $inner")
                }
                return
            }
        }

        val isAction = rawText.startsWith("\u0001ACTION ") && rawText.endsWith("\u0001")
        val rawCleanText = if (isAction) {
            rawText.removePrefix("\u0001ACTION ").removeSuffix("\u0001")
        } else {
            rawText
        }

        if (frame.command == "NOTICE" && rawTarget == "*") {
            emitLog("<- NOTICE *: $rawCleanText")
            return
        }

        // Suppress ZNC *playback control responses from creating a noisy DM window
        if (senderNick.equals("*playback", ignoreCase = true) && !isChannelTarget(rawTarget)) {
            emitLog("<- [*playback] $rawCleanText")
            return
        }

        // Handle traditional ZNC "*** Buffer Playback..." / "*** Playback Complete." boundaries
        val playbackKey = target.lowercase()
        when (ZncProtocolHelper.playbackMarker(senderNick, rawCleanText)) {
            ZncPlaybackMarker.START -> {
                implicitPlaybackBuffers[playbackKey] = mutableListOf()
                emitLog("<- ZNC buffer playback started for $target")
                return
            }
            ZncPlaybackMarker.END -> {
                val buffered = implicitPlaybackBuffers.remove(playbackKey).orEmpty()
                if (buffered.isNotEmpty()) {
                    _events.emit(
                        IrcEvent.HistoryBatchReceived(
                            serverId = config.id,
                            target = target,
                            messages = buffered.sortedBy { it.timestampEpochMs },
                        ),
                    )
                }
                emitLog("<- ZNC buffer playback completed for $target (${buffered.size} lines)")
                return
            }
            ZncPlaybackMarker.NONE -> Unit
        }

        val isBuffExtras = ZncProtocolHelper.isBuffExtrasMessage(
            senderNick = senderNick,
            host = frame.prefix?.host,
            isChannelTarget = isChannelTarget(rawTarget),
        )
        val cleanText = if (isBuffExtras) {
            ZncProtocolHelper.cleanBuffExtrasText(rawCleanText)
        } else {
            rawCleanText
        }
        val kind = when {
            isBuffExtras -> MessageKind.SYSTEM
            isAction -> MessageKind.ACTION
            frame.command == "NOTICE" -> MessageKind.NOTICE
            else -> MessageKind.CHAT
        }
        val effectiveSender = if (isBuffExtras) "*" else senderNick

        val parsed = IrcTextFormatter.format(cleanText)
        val serverTimeMs = IrcMessageParser.parseServerTimeMillis(frame.serverTimeIso)
        val timestamp = serverTimeMs ?: System.currentTimeMillis()
        val batchId = frame.batchId
        val inActiveBatch = batchId != null && activeBatches.containsKey(batchId)
        val inImplicitPlayback = implicitPlaybackBuffers.containsKey(playbackKey)
        val msgId = frame.msgId ?: if (serverTimeMs != null || inActiveBatch || inImplicitPlayback) {
            ZncProtocolHelper.deterministicFallbackMsgId(
                target = target,
                senderNick = effectiveSender,
                timestampEpochMs = timestamp,
                kind = kind,
                cleanContent = cleanText,
            )
        } else {
            "irc-${UUID.randomUUID()}"
        }

        val isZncModule = ZncProtocolHelper.isZncModuleNick(senderNick) || ZncProtocolHelper.isZncModuleNick(target)
        val isDirectMessage = !isChannelTarget(rawTarget)
        val message = ChatMessage(
            id = "${config.id}::$msgId",
            serverId = config.id,
            target = target,
            msgId = msgId,
            senderNick = effectiveSender,
            senderColorSeed = IrcTextFormatter.nickColorSeed(effectiveSender),
            timestampEpochMs = timestamp,
            rawContent = cleanText,
            formattedSpans = parsed.spans,
            mediaAttachments = parsed.mediaAttachments,
            replyTo = frame.replyToMsgId?.let { ReplyPreview(it, "", "") },
            kind = kind,
            isMine = isMine,
            isMention = !isMine && !isBuffExtras && !isZncModule && (
                isDirectMessage || IrcTextFormatter.containsMention(cleanText, currentNick)
                ),
            rawIrcLine = frame.rawLine,
        )

        // Treat messages whose server-time precedes our registration moment as historical playback
        val isPreConnectReplay = serverTimeMs != null &&
            registeredAtEpochMs > 0L &&
            serverTimeMs < registeredAtEpochMs - 3_000L

        when {
            inActiveBatch -> activeBatches[batchId]?.messages?.add(message)
            inImplicitPlayback -> implicitPlaybackBuffers[playbackKey]?.add(message)
            isPreConnectReplay -> _events.emit(
                IrcEvent.HistoryBatchReceived(
                    serverId = config.id,
                    target = target,
                    messages = listOf(message),
                ),
            )
            else -> _events.emit(IrcEvent.MessageReceived(config.id, message))
        }
    }

    private suspend fun handleTagMsg(frame: RawIrcFrame) {
        val rawTarget = frame.params.firstOrNull() ?: return
        val senderNick = frame.prefix?.nick ?: return
        val target = if (rawTarget.equals(currentNick, ignoreCase = true)) senderNick else rawTarget

        frame.typingState?.let { typing ->
            if (!senderNick.equals(currentNick, ignoreCase = true)) {
                val active = typing == "active" || typing == "paused"
                _events.emit(IrcEvent.TypingChanged(config.id, target, senderNick, active))
            }
        }

        val replyId = frame.replyToMsgId
        val react = frame.reactEmoji
        val unreact = frame.unreactEmoji
        if (!replyId.isNullOrBlank()) {
            if (!react.isNullOrBlank()) {
                _events.emit(IrcEvent.ReactionUpdated(config.id, target, replyId, react, senderNick, removed = false))
            } else if (!unreact.isNullOrBlank()) {
                _events.emit(IrcEvent.ReactionUpdated(config.id, target, replyId, unreact, senderNick, removed = true))
            }
        }
    }

    private suspend fun handleISupport(frame: RawIrcFrame) {
        val rawTokens = frame.params.drop(1)
            .takeWhile { ' ' !in it }
        if (rawTokens.isEmpty()) return
        for (token in rawTokens) {
            val key = token.substringBefore('=')
            val value = token.substringAfter('=', "")
            when (key.uppercase()) {
                "NETWORK" -> if (value.isNotBlank()) {
                    negotiatedServerName = value
                }
                "CHANTYPES" -> if (value.isNotBlank()) {
                    channelTypes = value
                }
                "PREFIX" -> if (value.isNotBlank()) {
                    prefixSpec = PrefixSpec.parseISupportPrefix(value)
                }
                "CHANMODES" -> if (value.isNotBlank()) {
                    chanModesSpec = ChanModesSpec.parseISupportChanModes(value)
                }
            }
        }
        emitLog("<- ISUPPORT: ${rawTokens.joinToString(" ")}")
    }

    private fun formatNumericText(frame: RawIrcFrame): String {
        val body = frame.params.drop(1)
        if (body.isEmpty()) return ""
        val first = body.firstOrNull().orEmpty()
        return if (body.size > 1 && isChannelTarget(first)) {
            "$first: ${body.drop(1).joinToString(" ")}"
        } else {
            body.joinToString(" ")
        }
    }

    private fun isChannelTarget(target: String): Boolean =
        target.isNotEmpty() && (target[0] in channelTypes || target[0] == '#' || target[0] == '&')

    private suspend fun emitSystemNotice(target: String, text: String, frame: RawIrcFrame) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val parsed = IrcTextFormatter.format(clean)
        val msgId = frame.msgId ?: "sys-${UUID.randomUUID()}"
        val timestamp = IrcMessageParser.parseServerTimeMillis(frame.serverTimeIso)
            ?: System.currentTimeMillis()
        _events.emit(
            IrcEvent.MessageReceived(
                serverId = config.id,
                message = ChatMessage(
                    id = "${config.id}::$msgId",
                    serverId = config.id,
                    target = target,
                    msgId = msgId,
                    senderNick = "*",
                    senderColorSeed = IrcTextFormatter.nickColorSeed("*"),
                    timestampEpochMs = timestamp,
                    rawContent = clean,
                    formattedSpans = parsed.spans,
                    mediaAttachments = parsed.mediaAttachments,
                    kind = MessageKind.SYSTEM,
                    isMine = false,
                    isMention = false,
                    rawIrcLine = frame.rawLine,
                ),
            ),
        )
    }

    private fun parseMemberToken(token: String): ChannelMember =
        IrcModeParser.parseMemberToken(token, prefixSpec)

    private suspend fun sendRaw(line: String, redactInLog: Boolean = false) {
        val written = withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val out = writer ?: return@withLock false
                runCatching {
                    out.write(line)
                    out.write("\r\n")
                    out.flush()
                    true
                }.getOrElse { err ->
                    if (err is CancellationException) throw err
                    false
                }
            }
        }
        if (!written) {
            if (!redactInLog) {
                emitLog("!! Dropped write (${line.substringBefore(' ')}): socket not ready")
            }
            return
        }
        if (!redactInLog && (line.startsWith("CAP ") || line.startsWith("NICK ") || line.startsWith("JOIN "))) {
            emitLog("-> $line")
        }
    }

    private suspend fun emitLog(message: String) {
        _events.emit(IrcEvent.LogLine(config.id, message))
    }

    private fun resetSessionState() {
        currentNick = config.nickname
        triedAltNick = false
        availableCaps.clear()
        enabledCaps.clear()
        capNegotiating = false
        saslInProgress = false
        scramAuth = null
        scramStep = 0
        registered = false
        registeredAtEpochMs = 0L
        negotiatedServerName = null
        channelTypes = "#&"
        prefixSpec = PrefixSpec.DEFAULT
        chanModesSpec = ChanModesSpec.DEFAULT
        channelSimpleModes.clear()
        pingSentAtMs = 0L
        lastLatencyMs = null
        namesBuffer.clear()
        channelListBuffer.clear()
        whoisBuffers.clear()
        activeBatches.clear()
        implicitPlaybackBuffers.clear()
    }

    private suspend fun updateState(state: ConnectionState) {
        _connectionState.value = state
        _events.emit(IrcEvent.ConnectionStateChanged(config.id, state))
    }

    private fun closeSocketQuietly() {
        runCatching { writer?.close() }
        runCatching { socket?.close() }
        writer = null
        socket = null
    }

    private data class BatchAccumulator(
        val type: String,
        val target: String,
        val messages: MutableList<ChatMessage> = mutableListOf(),
    )
}
