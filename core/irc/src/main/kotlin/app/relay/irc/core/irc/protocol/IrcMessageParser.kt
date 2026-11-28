package app.relay.irc.core.irc.protocol

import java.time.Instant

data class IrcPrefix(
    val raw: String,
    val nick: String,
    val user: String? = null,
    val host: String? = null,
) {
    companion object {
        fun parse(raw: String): IrcPrefix {
            val bangIdx = raw.indexOf('!')
            val atIdx = raw.indexOf('@')
            return when {
                bangIdx > 0 && atIdx > bangIdx -> IrcPrefix(
                    raw = raw,
                    nick = raw.substring(0, bangIdx),
                    user = raw.substring(bangIdx + 1, atIdx),
                    host = raw.substring(atIdx + 1),
                )
                atIdx > 0 -> IrcPrefix(
                    raw = raw,
                    nick = raw.substring(0, atIdx),
                    user = null,
                    host = raw.substring(atIdx + 1),
                )
                else -> IrcPrefix(raw = raw, nick = raw)
            }
        }
    }
}

data class RawIrcFrame(
    val rawLine: String,
    val tags: Map<String, String>,
    val prefix: IrcPrefix?,
    val command: String,
    val params: List<String>,
) {
    val serverTimeIso: String? get() = tags["time"]
    val msgId: String? get() = tags["msgid"]
    val replyToMsgId: String? get() = tags["+draft/reply"] ?: tags["+reply"]
    val reactEmoji: String? get() = tags["+draft/react"] ?: tags["+react"]
    val unreactEmoji: String? get() = tags["+draft/unreact"]
    val typingState: String? get() = tags["+typing"]
    val batchId: String? get() = tags["batch"]
    val accountTag: String? get() = tags["account"]

    fun trailingOrNull(index: Int = params.lastIndex): String? =
        params.getOrNull(index)
}

object IrcMessageParser {

    fun parse(line: String): RawIrcFrame? {
        val trimmed = line.trimEnd('\r', '\n')
        if (trimmed.isEmpty()) return null

        var cursor = 0
        val len = trimmed.length

        val tags = if (trimmed[cursor] == '@') {
            val spaceIdx = trimmed.indexOf(' ', startIndex = 1)
            if (spaceIdx == -1) return null
            val rawTags = trimmed.substring(1, spaceIdx)
            cursor = skipSpaces(trimmed, spaceIdx + 1)
            parseTags(rawTags)
        } else {
            emptyMap()
        }

        if (cursor >= len) return null

        val prefix = if (trimmed[cursor] == ':') {
            val spaceIdx = trimmed.indexOf(' ', startIndex = cursor + 1)
            if (spaceIdx == -1) return null
            val rawPrefix = trimmed.substring(cursor + 1, spaceIdx)
            cursor = skipSpaces(trimmed, spaceIdx + 1)
            IrcPrefix.parse(rawPrefix)
        } else {
            null
        }

        if (cursor >= len) return null

        val cmdSpaceIdx = trimmed.indexOf(' ', startIndex = cursor)
        val command: String
        if (cmdSpaceIdx == -1) {
            command = trimmed.substring(cursor).uppercase()
            return RawIrcFrame(trimmed, tags, prefix, command, emptyList())
        } else {
            command = trimmed.substring(cursor, cmdSpaceIdx).uppercase()
            cursor = skipSpaces(trimmed, cmdSpaceIdx + 1)
        }

        val params = mutableListOf<String>()
        while (cursor < len) {
            if (trimmed[cursor] == ':') {
                params += trimmed.substring(cursor + 1)
                break
            }
            val nextSpace = trimmed.indexOf(' ', startIndex = cursor)
            if (nextSpace == -1) {
                params += trimmed.substring(cursor)
                break
            } else {
                params += trimmed.substring(cursor, nextSpace)
                cursor = skipSpaces(trimmed, nextSpace + 1)
            }
        }

        return RawIrcFrame(
            rawLine = trimmed,
            tags = tags,
            prefix = prefix,
            command = command,
            params = params,
        )
    }

    fun parseTags(raw: String): Map<String, String> {
        if (raw.isEmpty()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        var start = 0
        while (start <= raw.length) {
            val semi = raw.indexOf(';', startIndex = start)
            val entry = if (semi == -1) raw.substring(start) else raw.substring(start, semi)
            if (entry.isNotEmpty()) {
                val eq = entry.indexOf('=')
                if (eq == -1) {
                    result[entry] = ""
                } else {
                    val key = entry.substring(0, eq)
                    val value = unescapeTagValue(entry.substring(eq + 1))
                    result[key] = value
                }
            }
            if (semi == -1) break
            start = semi + 1
        }
        return result
    }

    fun formatTags(tags: Map<String, String>): String {
        if (tags.isEmpty()) return ""
        return tags.entries.joinToString(prefix = "@", separator = ";") { (k, v) ->
            if (v.isEmpty()) k else "$k=${escapeTagValue(v)}"
        }
    }

    fun unescapeTagValue(value: String): String {
        if ('\\' !in value) return value
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    ':' -> sb.append(';')
                    's' -> sb.append(' ')
                    '\\' -> sb.append('\\')
                    'r' -> sb.append('\r')
                    'n' -> sb.append('\n')
                    else -> sb.append(value[i + 1])
                }
                i += 2
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    fun escapeTagValue(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            when (ch) {
                ';' -> sb.append("\\:")
                ' ' -> sb.append("\\s")
                '\\' -> sb.append("\\\\")
                '\r' -> sb.append("\\r")
                '\n' -> sb.append("\\n")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseServerTimeMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()
    }

    private fun skipSpaces(input: String, start: Int): Int {
        var i = start
        while (i < input.length && input[i] == ' ') {
            i++
        }
        return i
    }
}
