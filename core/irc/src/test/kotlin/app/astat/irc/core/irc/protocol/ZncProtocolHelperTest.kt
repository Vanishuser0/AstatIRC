package app.astat.irc.core.irc.protocol

import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.ZncCredentials
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ZncProtocolHelperTest {

    @Test
    fun `ZncCredentials formats and parses user client network password round-trip`() {
        val creds = ZncCredentials(
            username = "alice",
            clientId = "astatirc",
            network = "libera",
            password = "s3cr3t:with:colons",
        )
        val formatted = creds.formatPass()
        assertThat(formatted).isEqualTo("alice@astatirc/libera:s3cr3t:with:colons")

        val parsed = ZncCredentials.parsePass(formatted)
        assertThat(parsed).isEqualTo(creds)
    }

    @Test
    fun `ZncCredentials handles user and network without clientId`() {
        val parsed = ZncCredentials.parsePass("bob/oftc:hunter2")
        assertThat(parsed).isEqualTo(
            ZncCredentials(
                username = "bob",
                clientId = "",
                network = "oftc",
                password = "hunter2",
            ),
        )
        assertThat(parsed?.formatPass()).isEqualTo("bob/oftc:hunter2")
    }

    @Test
    fun `deterministicFallbackMsgId is stable across ZNC reconnects and distinguishes messages`() {
        val id1 = ZncProtocolHelper.deterministicFallbackMsgId(
            target = "Sora",
            senderNick = "Sora",
            timestampEpochMs = 1_764_900_000_000L,
            kind = MessageKind.CHAT,
            cleanContent = "Already read PM",
        )
        val id2 = ZncProtocolHelper.deterministicFallbackMsgId(
            target = "sora",
            senderNick = "sora",
            timestampEpochMs = 1_764_900_000_000L,
            kind = MessageKind.CHAT,
            cleanContent = "Already read PM",
        )
        val idDifferent = ZncProtocolHelper.deterministicFallbackMsgId(
            target = "sora",
            senderNick = "sora",
            timestampEpochMs = 1_764_900_005_000L,
            kind = MessageKind.CHAT,
            cleanContent = "New PM",
        )

        assertThat(id1).startsWith("znc-")
        assertThat(id1).isEqualTo(id2)
        assertThat(id1).isNotEqualTo(idDifferent)
    }

    @Test
    fun `formatPlaybackFromSeconds advances by 1ms to exclude last stored message`() {
        assertThat(ZncProtocolHelper.formatPlaybackFromSeconds(null)).isEqualTo("0")
        assertThat(ZncProtocolHelper.formatPlaybackFromSeconds(1_764_900_000_500L))
            .isEqualTo("1764900000.501")
    }

    @Test
    fun `buffextras channel messages are recognized and hostmasks cleaned`() {
        assertThat(
            ZncProtocolHelper.isBuffExtrasMessage(
                senderNick = "*buffextras",
                host = "znc.in",
                isChannelTarget = true,
            ),
        ).isTrue()
        assertThat(
            ZncProtocolHelper.isBuffExtrasMessage(
                senderNick = "*status",
                host = "znc.in",
                isChannelTarget = false,
            ),
        ).isFalse()

        assertThat(ZncProtocolHelper.cleanBuffExtrasText("elena!~elena@libera/user/elena joined"))
            .isEqualTo("elena joined")
        assertThat(ZncProtocolHelper.cleanBuffExtrasText("mina!~m@host set mode: +v sora"))
            .isEqualTo("mina set mode: +v sora")
    }

    @Test
    fun `recognizes ZNC playback markers batch types and module nicks`() {
        assertThat(ZncProtocolHelper.playbackMarker("***", "Buffer Playback..."))
            .isEqualTo(ZncPlaybackMarker.START)
        assertThat(ZncProtocolHelper.playbackMarker("***", "Playback Complete."))
            .isEqualTo(ZncPlaybackMarker.END)
        assertThat(ZncProtocolHelper.playbackMarker("alice", "Buffer Playback..."))
            .isEqualTo(ZncPlaybackMarker.NONE)

        assertThat(ZncProtocolHelper.isPlaybackBatchType("znc.in/playback")).isTrue()
        assertThat(ZncProtocolHelper.isPlaybackBatchType("chathistory")).isTrue()
        assertThat(ZncProtocolHelper.isZncModuleNick("*status")).isTrue()
        assertThat(ZncProtocolHelper.isZncModuleNick("*")).isFalse()
        assertThat(ZncProtocolHelper.isZncModuleNick("alice")).isFalse()
    }
}
