package app.astat.irc.core.irc.protocol

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class IrcMessageParserTest {

    @Test
    fun `parses IRCv3 tags with escapes, prefix, command, and trailing param`() {
        val line = "@time=2026-11-28T12:00:00.000Z;msgid=abc123;+draft/reply=prev\\:1\\s2 :alice!u@host.org PRIVMSG #design :Hello\\, world!"
        val frame = IrcMessageParser.parse(line)

        assertThat(frame).isNotNull()
        assertThat(frame!!.tags["time"]).isEqualTo("2026-11-28T12:00:00.000Z")
        assertThat(frame.msgId).isEqualTo("abc123")
        assertThat(frame.replyToMsgId).isEqualTo("prev;1 2")
        assertThat(frame.prefix?.nick).isEqualTo("alice")
        assertThat(frame.prefix?.user).isEqualTo("u")
        assertThat(frame.prefix?.host).isEqualTo("host.org")
        assertThat(frame.command).isEqualTo("PRIVMSG")
        assertThat(frame.params).containsExactly("#design", "Hello\\, world!").inOrder()
    }

    @Test
    fun `escapes and formats outgoing tags accurately`() {
        val formatted = IrcMessageParser.formatTags(
            linkedMapOf(
                "+draft/react" to "👍",
                "+draft/reply" to "id;with space",
            ),
        )
        assertThat(formatted).isEqualTo("@+draft/react=👍;+draft/reply=id\\:with\\sspace")
    }
}
