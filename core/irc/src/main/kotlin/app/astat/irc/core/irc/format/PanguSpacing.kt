package app.astat.irc.core.irc.format

/**
 * Paranoid text spacing for CJK (Chinese, Japanese, Korean) and half-width
 * Latin/digit/symbol readability (inspired by Vinta's Pangu & NagramX).
 *
 * Outgoing IRC messages skip `/` slash commands and preserve URLs, `#channels`,
 * inline code spans, and fenced code blocks untouched.
 */
object PanguSpacing {

    private const val CJK = "\u2e80-\u2eff\u2f00-\u2fdf\u3040-\u309f\u30a0-\u30fa\u30fc-\u30ff\u3100-\u312f\u3200-\u32ff\u3400-\u4dbf\u4e00-\u9fff\uf900-\ufaff"
    private const val ANS = "A-Za-z0-9\u0370-\u03ff"

    private val CJK_ANS = Regex("([$CJK])([$ANS@\\$%\\^&\\*\\-\\+=\\\\|/\u00a1-\u00ff\u2150-\u218f\u2700—\u27bf])")
    private val ANS_CJK = Regex("([$ANS~\\$%\\^&\\*\\-\\+=\\\\|/!;,\\.\\?:\u00a1-\u00ff\u2150-\u218f\u2700—\u27bf])([$CJK])")

    private val CJK_QUOTE = Regex("([$CJK])([\"'])")
    private val QUOTE_CJK = Regex("([\"'])([$CJK])")
    private val FIX_QUOTE = Regex("([\"'\\(\\[\\{<\u201c])(\\s*)(.+?)(\\s*)([\"'\\)\\]\\}>\u201d])")

    private val CJK_LEFT_BRACKET = Regex("([$CJK])([\\(\\[\\{<>\\u201c])")
    private val RIGHT_BRACKET_CJK = Regex("([\\)\\]\\}<>\\u201d])([$CJK])")

    private val CJK_HASH = Regex("([$CJK])(#([^\\s#]+))")
    private val HASH_CJK = Regex("(([^\\s#]+)#)([$CJK])")

    private val PROTECTED_SEGMENTS = Regex(
        "```[\\s\\S]*?```|`[^`\\n]+`|https?://[\\x21-\\x7E&&[^<>()\"']]+|(?<=^|[\\s(\\[{\"'<,])([#&][A-Za-z0-9_\\-+]{1,49})",
    )

    fun spacingText(text: String): String {
        if (text.length <= 1) return text
        var result = text
        result = CJK_QUOTE.replace(result, "$1 $2")
        result = QUOTE_CJK.replace(result, "$1 $2")
        result = FIX_QUOTE.replace(result) { m ->
            val open = m.groupValues[1]
            val inner = m.groupValues[3]
            val close = m.groupValues[5]
            "$open$inner$close"
        }
        result = CJK_LEFT_BRACKET.replace(result, "$1 $2")
        result = RIGHT_BRACKET_CJK.replace(result, "$1 $2")
        result = CJK_HASH.replace(result, "$1 $2")
        result = HASH_CJK.replace(result, "$1 $3")
        result = CJK_ANS.replace(result, "$1 $2")
        result = ANS_CJK.replace(result, "$1 $2")
        return result
    }

    /**
     * Applies Pangu spacing to an outgoing IRC message while skipping `/` commands
     * and keeping code blocks, inline code, URLs, and `#channel` tokens intact.
     */
    fun formatOutgoingMessage(raw: String): String {
        val trimmedStart = raw.trimStart()
        if (trimmedStart.startsWith("/")) return raw
        if (raw.length <= 1) return raw

        val out = StringBuilder(raw.length + 8)
        var cursor = 0
        for (match in PROTECTED_SEGMENTS.findAll(raw)) {
            if (match.range.first > cursor) {
                out.append(spacingText(raw.substring(cursor, match.range.first)))
            }
            val token = match.value
            // Insert space between preceding CJK char and protected URL/code token if needed
            if (out.isNotEmpty() && isCjkChar(out[out.length - 1]) && token.isNotEmpty() && !token[0].isWhitespace()) {
                out.append(' ')
            }
            out.append(token)
            cursor = match.range.last + 1
            if (cursor < raw.length && isCjkChar(raw[cursor])) {
                out.append(' ')
            }
        }
        if (cursor < raw.length) {
            out.append(spacingText(raw.substring(cursor)))
        }
        return out.toString()
    }

    fun wouldChangeOutgoing(raw: String): Boolean {
        if (raw.trimStart().startsWith("/")) return false
        return formatOutgoingMessage(raw) != raw
    }

    private fun isCjkChar(ch: Char): Boolean {
        val c = ch.code
        return c in 0x4E00..0x9FFF ||
            c in 0x3400..0x4DBF ||
            c in 0x3040..0x30FF ||
            c in 0x2E80..0x2EFF ||
            c in 0xF900..0xFAFF
    }
}
