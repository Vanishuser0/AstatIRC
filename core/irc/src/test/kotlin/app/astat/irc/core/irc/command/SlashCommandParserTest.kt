package app.astat.irc.core.irc.command

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SlashCommandParserTest {

    @Test
    fun `parses slash action, join, part, nick, topic, msg, quote, and escaped text`() {
        assertThat(SlashCommandParser.parse("/me waves happily"))
            .isEqualTo(ParsedSlashCommand.SendAction("waves happily"))

        assertThat(SlashCommandParser.parse("/join android-dev secret"))
            .isEqualTo(ParsedSlashCommand.JoinChannel("#android-dev", "secret"))

        assertThat(SlashCommandParser.parse("/part leaving for now"))
            .isEqualTo(ParsedSlashCommand.PartCurrentChannel(null, "leaving for now"))

        assertThat(SlashCommandParser.parse("/nick Astat2"))
            .isEqualTo(ParsedSlashCommand.ChangeNick("Astat2"))

        assertThat(SlashCommandParser.parse("/whois Elena"))
            .isEqualTo(ParsedSlashCommand.WhoisUser("Elena"))

        assertThat(SlashCommandParser.parse("/topic New Topic"))
            .isEqualTo(ParsedSlashCommand.ChannelTopic("New Topic"))

        assertThat(SlashCommandParser.parse("/msg Elena hello there"))
            .isEqualTo(ParsedSlashCommand.SendPrivateMessage("Elena", "hello there"))

        assertThat(SlashCommandParser.parse("/quote PRIVMSG #dev :hi"))
            .isEqualTo(ParsedSlashCommand.SendRaw("PRIVMSG #dev :hi"))

        assertThat(SlashCommandParser.parse("//not-a-command"))
            .isEqualTo(ParsedSlashCommand.SendPlainMessage("/not-a-command"))

        assertThat(SlashCommandParser.parse("/unknowncmd"))
            .isInstanceOf(ParsedSlashCommand.UnknownOrUsageError::class.java)
    }
}
