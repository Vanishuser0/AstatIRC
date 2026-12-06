package app.astat.irc.core.irc.protocol

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class IrcModeParserTest {

    @Test
    fun `parses ISUPPORT PREFIX and multi-prefix member tokens`() {
        val spec = PrefixSpec.parseISupportPrefix("(qaohv)~&@%+")
        val dualRole = IrcModeParser.parseMemberToken("@+alice", spec)
        assertThat(dualRole.nick).isEqualTo("alice")
        assertThat(dualRole.prefixSymbol).isEqualTo("@")
        assertThat(dualRole.prefixSymbols).isEqualTo("@+")
        assertThat(dualRole.rolePriority).isEqualTo(2)

        val founder = IrcModeParser.parseMemberToken("~founder", spec)
        assertThat(founder.rolePriority).isEqualTo(0)
        assertThat(founder.prefixSymbol).isEqualTo("~")
    }

    @Test
    fun `applyMemberModeChanges preserves remaining higher prefix when voice is removed`() {
        val initial = IrcModeParser.parseMemberToken("@+alice")
        val demoteVoice = MemberModeChange(
            nick = "alice",
            modeChar = 'v',
            prefixSymbol = '+',
            rolePriority = 4,
            added = false,
        )
        val afterVoiceRemoved = IrcModeParser.applyMemberModeChanges(initial, listOf(demoteVoice))
        assertThat(afterVoiceRemoved.prefixSymbol).isEqualTo("@")
        assertThat(afterVoiceRemoved.rolePriority).isEqualTo(2)

        val deop = MemberModeChange(
            nick = "alice",
            modeChar = 'o',
            prefixSymbol = '@',
            rolePriority = 2,
            added = false,
        )
        val afterDeop = IrcModeParser.applyMemberModeChanges(afterVoiceRemoved, listOf(deop))
        assertThat(afterDeop.prefixSymbol).isEmpty()
        assertThat(afterDeop.rolePriority).isEqualTo(5)
    }

    @Test
    fun `parseChannelModes handles parameterized modes and tracks plus-t and minus-t accurately`() {
        val chanModes = ChanModesSpec.parseISupportChanModes("beIq,k,lfj,imnpstcrMR")
        val rpl324 = IrcModeParser.parseChannelModes(
            modeParams = listOf("+ntkl", "hunter2", "150"),
            prefixSpec = PrefixSpec.DEFAULT,
            chanModesSpec = chanModes,
        )
        assertThat(rpl324.addedSimpleModes).containsAtLeast('n', 't', 'k', 'l')
        assertThat(rpl324.removedSimpleModes).isEmpty()
        assertThat(rpl324.memberChanges).isEmpty()

        val liveUpdate = IrcModeParser.parseChannelModes(
            modeParams = listOf("+b-t+o", "*!*@spam.example", "elena"),
            prefixSpec = PrefixSpec.DEFAULT,
            chanModesSpec = chanModes,
        )
        assertThat(liveUpdate.addedSimpleModes).isEmpty()
        assertThat(liveUpdate.removedSimpleModes).containsExactly('t')
        assertThat(liveUpdate.memberChanges).hasSize(1)
        assertThat(liveUpdate.memberChanges.first().nick).isEqualTo("elena")
        assertThat(liveUpdate.memberChanges.first().added).isTrue()
        assertThat(liveUpdate.memberChanges.first().rolePriority).isEqualTo(2)
    }
}
