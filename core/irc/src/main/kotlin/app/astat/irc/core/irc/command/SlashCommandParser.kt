package app.astat.irc.core.irc.command

import app.astat.irc.core.model.ChannelSummary

sealed interface ParsedSlashCommand {
    data class SendPlainMessage(val text: String) : ParsedSlashCommand
    data class SendAction(val text: String) : ParsedSlashCommand
    data class JoinChannel(val channel: String, val key: String? = null) : ParsedSlashCommand
    data class PartCurrentChannel(val channelOverride: String? = null, val reason: String? = null) : ParsedSlashCommand
    data class ChangeNick(val newNick: String) : ParsedSlashCommand
    data class WhoisUser(val nick: String) : ParsedSlashCommand
    data class ChannelTopic(val topic: String?) : ParsedSlashCommand
    data class KickUser(val nick: String, val reason: String? = null) : ParsedSlashCommand
    data class SendPrivateMessage(val target: String, val text: String) : ParsedSlashCommand
    data class SendNotice(val target: String, val text: String) : ParsedSlashCommand
    data class SetAway(val reason: String?) : ParsedSlashCommand
    data object ClearCurrentChannel : ParsedSlashCommand
    data class SendRaw(val line: String) : ParsedSlashCommand
    data class UnknownOrUsageError(val message: String) : ParsedSlashCommand
}

object SlashCommandParser {

    fun parse(rawInput: String): ParsedSlashCommand {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ParsedSlashCommand.SendPlainMessage("")
        if (trimmed.startsWith("//")) {
            return ParsedSlashCommand.SendPlainMessage(trimmed.substring(1))
        }
        if (!trimmed.startsWith("/")) {
            return ParsedSlashCommand.SendPlainMessage(trimmed)
        }

        val withoutSlash = trimmed.substring(1)
        val firstSpace = withoutSlash.indexOf(' ')
        val cmd = (if (firstSpace == -1) withoutSlash else withoutSlash.substring(0, firstSpace)).lowercase()
        val rest = if (firstSpace == -1) "" else withoutSlash.substring(firstSpace + 1).trimStart()

        return when (cmd) {
            "me" -> {
                if (rest.isBlank()) {
                    ParsedSlashCommand.UnknownOrUsageError("Usage: /me <action text>")
                } else {
                    ParsedSlashCommand.SendAction(rest.trimEnd())
                }
            }
            "join", "j" -> {
                val (targetToken, keyToken) = splitFirstWord(rest)
                val channel = ChannelSummary.normalizeChannelName(targetToken)
                if (channel.isEmpty()) {
                    ParsedSlashCommand.UnknownOrUsageError("Usage: /join <#channel> [key]")
                } else {
                    ParsedSlashCommand.JoinChannel(
                        channel = channel,
                        key = keyToken.trim().takeIf { it.isNotEmpty() },
                    )
                }
            }
            "part", "leave", "close" -> {
                val (firstWord, remainder) = splitFirstWord(rest)
                if (firstWord.startsWith("#") || firstWord.startsWith("&")) {
                    val ch = ChannelSummary.normalizeChannelName(firstWord)
                    ParsedSlashCommand.PartCurrentChannel(
                        channelOverride = ch.ifEmpty { null },
                        reason = remainder.trim().takeIf { it.isNotEmpty() },
                    )
                } else {
                    ParsedSlashCommand.PartCurrentChannel(
                        channelOverride = null,
                        reason = rest.trim().takeIf { it.isNotEmpty() },
                    )
                }
            }
            "nick" -> {
                val newNick = rest.substringBefore(' ').trim()
                if (newNick.isEmpty()) {
                    ParsedSlashCommand.UnknownOrUsageError("Usage: /nick <newNickname>")
                } else {
                    ParsedSlashCommand.ChangeNick(newNick)
                }
            }
            "whois" -> {
                val targetNick = rest.substringBefore(' ').trim()
                if (targetNick.isEmpty()) {
                    ParsedSlashCommand.UnknownOrUsageError("Usage: /whois <nickname>")
                } else {
                    ParsedSlashCommand.WhoisUser(targetNick)
                }
            }
            "topic" -> {
                ParsedSlashCommand.ChannelTopic(topic = rest.trim().takeIf { it.isNotEmpty() })
            }
            "kick" -> {
                val (targetNick, reason) = splitFirstWord(rest)
                if (targetNick.isBlank()) {
                    ParsedSlashCommand.UnknownOrUsageError("Usage: /kick <nickname> [reason]")
                } else {
                    ParsedSlashCommand.KickUser(
                        nick = targetNick,
                        reason = reason.trim().takeIf { it.isNotEmpty() },
                    )
                }
            }
            "msg", "query" -> {
                val (target, body) = splitFirstWord(rest)
                if (target.isBlank() || body.isBlank()) {
                    ParsedSlashCommand.UnknownOrUsageError("Usage: /msg <target> <message>")
                } else {
                    ParsedSlashCommand.SendPrivateMessage(target = target, text = body.trimEnd())
                }
            }
            "notice" -> {
                val (target, body) = splitFirstWord(rest)
                if (target.isBlank() || body.isBlank()) {
                    ParsedSlashCommand.UnknownOrUsageError("Usage: /notice <target> <message>")
                } else {
                    ParsedSlashCommand.SendNotice(target = target, text = body.trimEnd())
                }
            }
            "away" -> {
                ParsedSlashCommand.SetAway(reason = rest.trim().takeIf { it.isNotEmpty() })
            }
            "clear" -> ParsedSlashCommand.ClearCurrentChannel
            "quote", "raw" -> {
                if (rest.isBlank()) {
                    ParsedSlashCommand.UnknownOrUsageError("Usage: /quote <raw IRC command>")
                } else {
                    ParsedSlashCommand.SendRaw(rest.trim())
                }
            }
            else -> ParsedSlashCommand.UnknownOrUsageError(
                "Unknown command /$cmd. Supported: /me, /join, /part, /nick, /whois, /topic, /kick, /msg, /notice, /away, /clear, /quote",
            )
        }
    }

    private fun splitFirstWord(input: String): Pair<String, String> {
        val trimmed = input.trimStart()
        if (trimmed.isEmpty()) return "" to ""
        val idx = trimmed.indexOf(' ')
        return if (idx == -1) {
            trimmed to ""
        } else {
            trimmed.substring(0, idx) to trimmed.substring(idx + 1)
        }
    }
}
