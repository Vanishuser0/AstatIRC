package app.astat.irc.core.irc.protocol

import app.astat.irc.core.model.MessageKind
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

enum class ZncPlaybackMarker {
    START,
    END,
    NONE,
}

object ZncProtocolHelper {

    private val leadingMaskRegex = Regex("""^([^\s!]+)![^\s@]+@\S+\s+""")

    fun isZncModuleNick(nick: String): Boolean =
        nick.length > 1 && nick.startsWith("*")

    fun isPlaybackBatchType(batchType: String): Boolean =
        batchType.equals("chathistory", ignoreCase = true) ||
            batchType.equals("znc.in/playback", ignoreCase = true)

    fun isBuffExtrasMessage(
        senderNick: String,
        host: String?,
        isChannelTarget: Boolean,
    ): Boolean {
        if (!isChannelTarget) return false
        if (senderNick.equals("*buffextras", ignoreCase = true)) return true
        return host.equals("znc.in", ignoreCase = true) && isZncModuleNick(senderNick)
    }

    fun cleanBuffExtrasText(rawText: String): String =
        leadingMaskRegex.replaceFirst(rawText.trim(), "$1 ")

    fun playbackMarker(senderNick: String, content: String): ZncPlaybackMarker {
        if (senderNick != "***") return ZncPlaybackMarker.NONE
        val normalized = content.trim()
        return when {
            normalized.equals("Buffer Playback...", ignoreCase = true) -> ZncPlaybackMarker.START
            normalized.equals("Playback Complete.", ignoreCase = true) -> ZncPlaybackMarker.END
            else -> ZncPlaybackMarker.NONE
        }
    }

    /**
     * Formats an epoch millisecond watermark for `PRIVMSG *playback :PLAY * <from>`.
     * Adds 1ms because ZNC's playback module filters with strict `from < Timestamp(tv)`.
     */
    fun formatPlaybackFromSeconds(lastKnownEpochMs: Long?): String {
        if (lastKnownEpochMs == null || lastKnownEpochMs <= 0L) return "0"
        val seconds = (lastKnownEpochMs + 1L) / 1000.0
        return String.format(Locale.US, "%.3f", seconds)
    }

    fun formatPlaybackToSeconds(epochMs: Long): String {
        val seconds = epochMs.coerceAtLeast(0L) / 1000.0
        return String.format(Locale.US, "%.3f", seconds)
    }

    /**
     * Generates a stable, deterministic fallback msgId when ZNC replays messages with `@time`
     * (or inside a playback/history batch) without an IRCv3 `msgid` tag.
     */
    fun deterministicFallbackMsgId(
        target: String,
        senderNick: String,
        timestampEpochMs: Long,
        kind: MessageKind,
        cleanContent: String,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val material = buildString {
            append(target.lowercase(Locale.ROOT))
            append('|')
            append(senderNick.lowercase(Locale.ROOT))
            append('|')
            append(timestampEpochMs)
            append('|')
            append(kind.name)
            append('|')
            append(cleanContent)
        }
        val bytes = digest.digest(material.toByteArray(StandardCharsets.UTF_8))
        val hex = StringBuilder(24)
        for (i in 0 until 12) {
            val v = bytes[i].toInt() and 0xFF
            hex.append(HEX_CHARS[v ushr 4])
            hex.append(HEX_CHARS[v and 0x0F])
        }
        return "znc-$hex"
    }

    private const val HEX_CHARS = "0123456789abcdef"
}
