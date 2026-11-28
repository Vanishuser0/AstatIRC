package app.astat.irc.core.irc.format

import app.astat.irc.core.model.FormattedSpan
import app.astat.irc.core.model.MediaTrustLevel
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class IrcTextFormatterTest {

    @Test
    fun `extracts fenced code blocks, inline code, mIRC bold, and classifies media`() {
        val input = "\u0002Bold\u000F and `val x = 1` https://images.unsplash.com/photo-1.jpg " +
            "and http://untrusted.local/pic.png\n```kotlin\nfun hi() = Unit\n```"
        val parsed = IrcTextFormatter.format(input)

        assertThat(parsed.spans.any { it is FormattedSpan.StyledText && it.bold && it.text == "Bold" }).isTrue()
        assertThat(parsed.spans.any { it is FormattedSpan.InlineCode && it.text == "val x = 1" }).isTrue()
        assertThat(parsed.spans.any { it is FormattedSpan.CodeBlock && it.language == "kotlin" }).isTrue()

        assertThat(parsed.mediaAttachments).hasSize(2)
        assertThat(parsed.mediaAttachments[0].trustLevel).isEqualTo(MediaTrustLevel.TRUSTED_HTTPS)
        assertThat(parsed.mediaAttachments[1].trustLevel).isEqualTo(MediaTrustLevel.UNTRUSTED_EXTERNAL)
    }

    @Test
    fun `word boundary mention matcher ignores partial nick substrings`() {
        assertThat(IrcTextFormatter.containsMention("AstatUser: ping", "AstatUser")).isTrue()
        assertThat(IrcTextFormatter.containsMention("AstatUser2: ping", "AstatUser")).isFalse()
    }
}
