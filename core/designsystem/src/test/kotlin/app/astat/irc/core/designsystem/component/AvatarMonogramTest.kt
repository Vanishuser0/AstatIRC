package app.astat.irc.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarMonogramTest {

    @Test
    fun derivesDistinctiveChannelMonograms() {
        assertEquals("IS", deriveChannelMonogram("#ircv3-spec"))
        assertEquals("AD", deriveChannelMonogram("#android_dev"))
        assertEquals("DM", deriveChannelMonogram("##design.motion"))
        assertEquals("LI", deriveChannelMonogram("#libera"))
        assertEquals("KO", deriveChannelMonogram("&kotlin"))
        assertEquals("中", deriveChannelMonogram("#中文技术交流"))
        assertEquals("A", deriveChannelMonogram("#a"))
        assertEquals("#", deriveChannelMonogram("#"))
        assertEquals("#", deriveChannelMonogram(""))
    }
}
