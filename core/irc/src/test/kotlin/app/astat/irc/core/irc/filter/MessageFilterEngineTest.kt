package app.astat.irc.core.irc.filter

import app.astat.irc.core.model.ChannelRegexFilters
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.MessageFilterPreferences
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.RegexFilterRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageFilterEngineTest {

    private fun sampleMessage(
        id: String = "m1",
        sender: String = "spammer",
        content: String = "Buy FREE crypto now!",
        isMine: Boolean = false,
        kind: MessageKind = MessageKind.CHAT,
    ): ChatMessage = ChatMessage(
        id = id,
        serverId = "s1",
        target = "#general",
        msgId = id,
        senderNick = sender,
        senderColorSeed = sender.hashCode(),
        rawContent = content,
        timestampEpochMs = 1_700_000_000_000L,
        isMine = isMine,
        kind = kind,
    )

    @Test
    fun `applies shared rules, case sensitivity, per-channel rules, exclusions, and DM toggle`() {
        val engine = MessageFilterEngine()
        val prefs = MessageFilterPreferences(
            enabled = true,
            enableInDirectMessages = false,
            sharedRules = listOf(
                RegexFilterRule(id = "r1", pattern = "crypto", caseInsensitive = true),
                RegexFilterRule(id = "r2", pattern = "EXACT", caseInsensitive = false),
            ),
            channelRules = listOf(
                ChannelRegexFilters(
                    channelId = "s1::#dev",
                    rules = listOf(RegexFilterRule(id = "c1", pattern = "build\\s+bot", caseInsensitive = true)),
                ),
            ),
            excludedChannelIds = setOf("s1::#unfiltered"),
        )

        // Matches shared case-insensitive rule
        assertTrue(engine.isFiltered("s1::#general", isDirectMessage = false, sampleMessage(), prefs))
        // Respects case-sensitive rule
        assertFalse(engine.isFiltered("s1::#general", isDirectMessage = false, sampleMessage(id = "m2", content = "exact match"), prefs))
        assertTrue(engine.isFiltered("s1::#general", isDirectMessage = false, sampleMessage(id = "m3", content = "EXACT match"), prefs))
        // Excluded channel skips shared rules
        assertFalse(engine.isFiltered("s1::#unfiltered", isDirectMessage = false, sampleMessage(id = "m4"), prefs))
        // DM skips shared rules when enableInDirectMessages is false
        assertFalse(engine.isFiltered("s1::alice", isDirectMessage = true, sampleMessage(id = "m5"), prefs))
        // DM applies shared rules when enableInDirectMessages is true
        assertTrue(
            engine.isFiltered(
                "s1::alice",
                isDirectMessage = true,
                sampleMessage(id = "m6"),
                prefs.copy(enableInDirectMessages = true),
            ),
        )
        // Per-channel rule matches only its channel
        assertTrue(engine.isFiltered("s1::#dev", isDirectMessage = false, sampleMessage(id = "m7", content = "Build Bot passed"), prefs))
        assertFalse(engine.isFiltered("s1::#general", isDirectMessage = false, sampleMessage(id = "m8", content = "Build Bot passed"), prefs))
    }

    @Test
    fun `shadowban hides nick case-insensitively and never hides own or system messages`() {
        val engine = MessageFilterEngine()
        val prefs = MessageFilterPreferences(
            enabled = true,
            shadowBannedNicks = setOf("TrollBot"),
        )

        assertTrue(engine.isFiltered("s1::#general", false, sampleMessage(id = "s1", sender = "trollbot", content = "hi"), prefs))
        assertFalse(engine.isFiltered("s1::#general", false, sampleMessage(id = "s2", sender = "trollbot", content = "hi", isMine = true), prefs))
        assertFalse(engine.isFiltered("s1::#general", false, sampleMessage(id = "s3", sender = "trollbot", content = "joined", kind = MessageKind.SYSTEM), prefs))
        assertFalse(engine.isFiltered("s1::#general", false, sampleMessage(id = "s4", sender = "trollbot", content = "hi"), prefs.copy(enabled = false)))
    }

    @Test
    fun `validates regex patterns and round-trips JSON export and import`() {
        assertNull(MessageFilterEngine.validateRegex("^https?://spam\\.example/.*$"))
        assertNotNull(MessageFilterEngine.validateRegex("[unclosed"))
        assertNotNull(MessageFilterEngine.validateRegex("   "))

        val original = MessageFilterPreferences(
            enabled = true,
            enableInDirectMessages = true,
            sharedRules = listOf(RegexFilterRule(id = "r1", pattern = "spam\\d+", caseInsensitive = true)),
            shadowBannedNicks = setOf("noisy_bot"),
            excludedChannelIds = setOf("s1::#ops"),
        )
        val json = original.exportJson()
        val decoded = MessageFilterPreferences.importJson(json).getOrNull()
        assertEquals(original, decoded)
        assertTrue(MessageFilterPreferences.importJson("{not valid json").isFailure)
    }
}
