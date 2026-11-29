package app.astat.irc.core.database.mapper

import app.astat.irc.core.database.entity.ChannelEntity
import app.astat.irc.core.database.entity.ServerEntity
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChannelType
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.SaslMechanism
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.Json

fun ServerEntity.toModel(): IrcServerConfig {
    val channels = runCatching {
        Json.decodeFromString<List<String>>(autoJoinChannelsJson)
    }.getOrDefault(emptyList())
    return IrcServerConfig(
        id = id,
        name = name,
        host = host,
        port = port,
        useTls = useTls,
        nickname = nickname,
        username = username,
        realname = realname,
        altNickname = altNickname,
        serverPassword = serverPassword,
        acceptInvalidCerts = acceptInvalidCerts,
        clientCertAlias = clientCertAlias,
        saslMechanism = runCatching { SaslMechanism.valueOf(saslMechanism) }.getOrDefault(SaslMechanism.NONE),
        saslUsername = saslUsername,
        saslPassword = saslPassword,
        autoJoinChannels = channels.toImmutableList(),
        isSandboxDemo = isSandboxDemo,
        keepAliveForeground = keepAliveForeground,
        createdAtEpochMs = createdAtEpochMs,
        sortOrder = sortOrder,
    )
}

fun IrcServerConfig.toEntity(): ServerEntity = ServerEntity(
    id = id,
    name = name,
    host = host,
    port = port,
    useTls = useTls,
    nickname = nickname,
    username = username,
    realname = realname,
    altNickname = altNickname,
    serverPassword = serverPassword,
    acceptInvalidCerts = acceptInvalidCerts,
    clientCertAlias = clientCertAlias,
    saslMechanism = saslMechanism.name,
    saslUsername = saslUsername,
    saslPassword = saslPassword,
    autoJoinChannelsJson = Json.encodeToString(autoJoinChannels.toList()),
    isSandboxDemo = isSandboxDemo,
    keepAliveForeground = keepAliveForeground,
    createdAtEpochMs = createdAtEpochMs,
    sortOrder = sortOrder,
)

fun ChannelEntity.toModel(): ChannelSummary = ChannelSummary(
    id = id,
    serverId = serverId,
    serverName = serverName,
    target = target,
    type = runCatching { ChannelType.valueOf(type) }.getOrDefault(ChannelType.CHANNEL),
    topic = topic,
    lastMessagePreview = lastMessagePreview,
    lastSenderNick = lastSenderNick,
    lastTimestampEpochMs = lastTimestampEpochMs,
    unreadCount = unreadCount,
    mentionCount = mentionCount,
    memberCount = memberCount,
    isJoined = isJoined,
)
