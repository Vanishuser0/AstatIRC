package app.astat.irc.core.irc.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZalgoAndPanguTest {

    @Test
    fun `zalgo sanitizer strips stacked diacritics and overlay marks while preserving single accents`() {
        // Decomposed e + acute (single combining mark) is preserved
        val normalDecomposed = "cafe\u0301"
        assertEquals(normalDecomposed, ZalgoSanitizer.sanitize(normalDecomposed))

        // Stacked Zalgo marks (>= 2 combining marks) are stripped
        val zalgo = "H\u0301\u0302\u0303e\u0315\u0316l\u0334l\u0308\u0309o"
        assertEquals("Hello", ZalgoSanitizer.sanitize(zalgo))

        // Single overlay combining mark (0x0334..0x0338) is stripped
        val strikeOverlay = "T\u0336est"
        assertEquals("Test", ZalgoSanitizer.sanitize(strikeOverlay))

        // Plain ASCII fast path
        assertEquals("plain text", ZalgoSanitizer.sanitize("plain text"))
    }

    @Test
    fun `pangu spacing adds spaces between CJK and Latin or digits`() {
        assertEquals("使用 AstatIRC 连接 IRCv3 频道", PanguSpacing.formatOutgoingMessage("使用AstatIRC连接IRCv3频道"))
        assertEquals("版本 2.0 发布", PanguSpacing.formatOutgoingMessage("版本2.0发布"))
        assertTrue(PanguSpacing.wouldChangeOutgoing("测试123"))
        assertFalse(PanguSpacing.wouldChangeOutgoing("测试 123"))
    }

    @Test
    fun `pangu skips slash commands and protects URLs, channels, and code`() {
        // Slash commands untouched
        assertEquals("/topic 欢迎使用AstatIRC", PanguSpacing.formatOutgoingMessage("/topic 欢迎使用AstatIRC"))
        assertFalse(PanguSpacing.wouldChangeOutgoing("/join #测试123"))

        // URLs untouched
        val withUrl = "看这里https://example.com/v2/test吧"
        assertEquals("看这里 https://example.com/v2/test 吧", PanguSpacing.formatOutgoingMessage(withUrl))

        // Inline code untouched
        val withInlineCode = "运行`fooBar123中文`即可"
        assertEquals("运行 `fooBar123中文` 即可", PanguSpacing.formatOutgoingMessage(withInlineCode))

        // Fenced code untouched
        val withCodeBlock = "示例\n```kotlin\nval x = \"中文123\"\n```"
        assertTrue(PanguSpacing.formatOutgoingMessage(withCodeBlock).contains("val x = \"中文123\""))

        // #channel untouched
        val withChannel = "加入 #linux-zh 频道"
        assertEquals("加入 #linux-zh 频道", PanguSpacing.formatOutgoingMessage(withChannel))
    }
}
