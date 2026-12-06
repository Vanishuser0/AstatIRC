package app.astat.irc.core.irc.format

import app.astat.irc.core.model.FormattedSpan
import app.astat.irc.core.model.MediaAttachment
import app.astat.irc.core.model.MediaTrustLevel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import java.net.URI
import kotlin.math.absoluteValue

data class ParsedMessageContent(
    val spans: ImmutableList<FormattedSpan>,
    val mediaAttachments: ImmutableList<MediaAttachment>,
    val previewExcerpt: String,
)

object IrcTextFormatter {

    private val FENCED_CODE_REGEX = Regex("```([a-zA-Z0-9_+-]*)\\n?([\\s\\S]*?)```")
    private val INLINE_CODE_REGEX = Regex("`([^`\\n]+)`")
    private val MARKDOWN_BOLD_REGEX = Regex("\\*\\*(?!\\s)([^*\n]+?)(?<!\\s)\\*\\*")
    private val URL_REGEX = Regex("https?://[^\\s<>()\"']+")
    private val CHANNEL_REGEX = Regex("(?<=^|[\\s(\\[{\"'<,])([#&][A-Za-z0-9_\\-+]{1,49})")

    private val TRUSTED_MEDIA_HOSTS = setOf(
        "i.imgur.com",
        "imgur.com",
        "avatars.githubusercontent.com",
        "raw.githubusercontent.com",
        "user-images.githubusercontent.com",
        "images.unsplash.com",
        "cdn.discordapp.com",
        "media.discordapp.net",
        "media.tenor.com",
        "pbs.twimg.com",
        "upload.wikimedia.org",
    )

    private val IMAGE_EXTENSIONS = setOf(".png", ".jpg", ".jpeg", ".webp", ".gif", ".avif")

    fun format(raw: String): ParsedMessageContent {
        val spans = mutableListOf<FormattedSpan>()
        val media = mutableListOf<MediaAttachment>()
        val seenUrls = hashSetOf<String>()

        var cursor = 0
        for (match in FENCED_CODE_REGEX.findAll(raw)) {
            if (match.range.first > cursor) {
                parseInlineSegment(
                    segment = raw.substring(cursor, match.range.first),
                    spans = spans,
                    media = media,
                    seenUrls = seenUrls,
                )
            }
            val lang = match.groupValues[1].takeIf { it.isNotBlank() }
            val code = match.groupValues[2].trim('\n', '\r')
            if (code.isNotEmpty()) {
                spans += FormattedSpan.CodeBlock(text = code, language = lang)
            }
            cursor = match.range.last + 1
        }
        if (cursor < raw.length) {
            parseInlineSegment(
                segment = raw.substring(cursor),
                spans = spans,
                media = media,
                seenUrls = seenUrls,
            )
        }

        val excerpt = stripFormatting(raw).replace('\n', ' ').trim().take(160)
        return ParsedMessageContent(
            spans = spans.toImmutableList(),
            mediaAttachments = media.toImmutableList(),
            previewExcerpt = excerpt,
        )
    }

    /**
     * Parses translated message text into clickable rich [FormattedSpan]s (URLs, #channels,
     * inline code, code blocks, and optional Markdown **bold** -> mIRC bold).
     */
    fun formatTranslated(text: String, keepMarkdown: Boolean = true): ImmutableList<FormattedSpan> {
        if (text.isEmpty()) return emptyList<FormattedSpan>().toImmutableList()
        if (!keepMarkdown) {
            return format(text.replace("`", "")).spans
        }
        val normalized = convertMarkdownBoldOutsideCode(text)
        return format(normalized).spans
    }

    private fun convertMarkdownBoldOutsideCode(text: String): String {
        if (!text.contains("**")) return text
        val out = StringBuilder(text.length)
        var cursor = 0
        val codeRegex = Regex("```[\\s\\S]*?```|`[^`\\n]+`|https?://[^\\s<>()\"']+")
        for (match in codeRegex.findAll(text)) {
            if (match.range.first > cursor) {
                val plain = text.substring(cursor, match.range.first)
                out.append(MARKDOWN_BOLD_REGEX.replace(plain) { "\u0002${it.groupValues[1]}\u0002" })
            }
            out.append(match.value)
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            val tail = text.substring(cursor)
            out.append(MARKDOWN_BOLD_REGEX.replace(tail) { "\u0002${it.groupValues[1]}\u0002" })
        }
        return out.toString()
    }

    private fun parseInlineSegment(
        segment: String,
        spans: MutableList<FormattedSpan>,
        media: MutableList<MediaAttachment>,
        seenUrls: MutableSet<String>,
    ) {
        var cursor = 0
        for (codeMatch in INLINE_CODE_REGEX.findAll(segment)) {
            if (codeMatch.range.first > cursor) {
                parseMircAndUrls(
                    text = segment.substring(cursor, codeMatch.range.first),
                    spans = spans,
                    media = media,
                    seenUrls = seenUrls,
                )
            }
            spans += FormattedSpan.InlineCode(text = codeMatch.groupValues[1])
            cursor = codeMatch.range.last + 1
        }
        if (cursor < segment.length) {
            parseMircAndUrls(
                text = segment.substring(cursor),
                spans = spans,
                media = media,
                seenUrls = seenUrls,
            )
        }
    }

    private fun parseMircAndUrls(
        text: String,
        spans: MutableList<FormattedSpan>,
        media: MutableList<MediaAttachment>,
        seenUrls: MutableSet<String>,
    ) {
        var cursor = 0
        for (urlMatch in URL_REGEX.findAll(text)) {
            if (urlMatch.range.first > cursor) {
                parseChannelsAndMirc(text.substring(cursor, urlMatch.range.first), spans)
            }
            val cleanUrl = urlMatch.value.trimEnd('.', ',', ')', ']', ';')
            spans += FormattedSpan.Link(text = cleanUrl, url = cleanUrl)
            if (seenUrls.add(cleanUrl)) {
                classifyMedia(cleanUrl)?.let { media += it }
            }
            val consumedLen = cleanUrl.length
            cursor = urlMatch.range.first + consumedLen
        }
        if (cursor < text.length) {
            parseChannelsAndMirc(text.substring(cursor), spans)
        }
    }

    private fun parseChannelsAndMirc(text: String, spans: MutableList<FormattedSpan>) {
        var cursor = 0
        for (chMatch in CHANNEL_REGEX.findAll(text)) {
            if (chMatch.range.first > cursor) {
                spans += parseMircRuns(text.substring(cursor, chMatch.range.first))
            }
            val channelToken = chMatch.groupValues[1]
            spans += FormattedSpan.ChannelLink(text = channelToken, channelName = channelToken)
            cursor = chMatch.range.last + 1
        }
        if (cursor < text.length) {
            spans += parseMircRuns(text.substring(cursor))
        }
    }

    fun parseMircRuns(text: String): List<FormattedSpan> {
        if (text.isEmpty()) return emptyList()
        val result = mutableListOf<FormattedSpan>()
        val buf = StringBuilder()

        var bold = false
        var italic = false
        var underline = false
        var strikethrough = false
        var monospace = false
        var fg: Int? = null
        var bg: Int? = null

        fun flush() {
            if (buf.isNotEmpty()) {
                result += FormattedSpan.StyledText(
                    text = buf.toString(),
                    bold = bold,
                    italic = italic,
                    underline = underline,
                    strikethrough = strikethrough,
                    monospace = monospace,
                    fgColorIndex = fg,
                    bgColorIndex = bg,
                )
                buf.clear()
            }
        }

        var i = 0
        while (i < text.length) {
            when (val ch = text[i]) {
                '\u0002' -> {
                    flush()
                    bold = !bold
                    i++
                }
                '\u001D' -> {
                    flush()
                    italic = !italic
                    i++
                }
                '\u001F' -> {
                    flush()
                    underline = !underline
                    i++
                }
                '\u001E' -> {
                    flush()
                    strikethrough = !strikethrough
                    i++
                }
                '\u0011' -> {
                    flush()
                    monospace = !monospace
                    i++
                }
                '\u0016' -> {
                    flush()
                    val prevFg = fg
                    fg = bg
                    bg = prevFg
                    i++
                }
                '\u000F' -> {
                    flush()
                    bold = false
                    italic = false
                    underline = false
                    strikethrough = false
                    monospace = false
                    fg = null
                    bg = null
                    i++
                }
                '\u0003' -> {
                    flush()
                    i++
                    val fgStart = i
                    while (i < text.length && i - fgStart < 2 && text[i].isDigit()) i++
                    if (i > fgStart) {
                        fg = text.substring(fgStart, i).toIntOrNull()
                        if (i < text.length && text[i] == ',') {
                            val bgStart = i + 1
                            var j = bgStart
                            while (j < text.length && j - bgStart < 2 && text[j].isDigit()) j++
                            if (j > bgStart) {
                                bg = text.substring(bgStart, j).toIntOrNull()
                                i = j
                            }
                        }
                    } else {
                        fg = null
                        bg = null
                    }
                }
                else -> {
                    buf.append(ch)
                    i++
                }
            }
        }
        flush()
        return result
    }

    fun plainPreview(raw: String): String =
        stripFormatting(raw)
            .replace("```", " ")
            .replace("`", "")
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()

    fun stripFormatting(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            when (raw[i]) {
                '\u0002', '\u001D', '\u001F', '\u001E', '\u0011', '\u0016', '\u000F' -> i++
                '\u0003' -> {
                    i++
                    var digits = 0
                    while (i < raw.length && digits < 2 && raw[i].isDigit()) {
                        i++
                        digits++
                    }
                    if (digits > 0 && i < raw.length && raw[i] == ',') {
                        var bgDigits = 0
                        var j = i + 1
                        while (j < raw.length && bgDigits < 2 && raw[j].isDigit()) {
                            j++
                            bgDigits++
                        }
                        if (bgDigits > 0) i = j
                    }
                }
                else -> {
                    sb.append(raw[i])
                    i++
                }
            }
        }
        return sb.toString()
    }

    fun classifyMedia(url: String): MediaAttachment? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path?.lowercase().orEmpty()
        val isImageExt = IMAGE_EXTENSIONS.any { path.endsWith(it) }
        val isTrustedHost = host in TRUSTED_MEDIA_HOSTS
        if (!isImageExt && !isTrustedHost) return null

        val trust = if (scheme == "https" && isTrustedHost) {
            MediaTrustLevel.TRUSTED_HTTPS
        } else {
            MediaTrustLevel.UNTRUSTED_EXTERNAL
        }
        return MediaAttachment(
            url = url,
            host = host,
            trustLevel = trust,
            isImage = isImageExt || isTrustedHost,
        )
    }

    fun nickColorSeed(nick: String): Int {
        var h = 0x811c9dc5.toInt()
        for (ch in nick.lowercase()) {
            h = h xor ch.code
            h *= 0x01000193
        }
        return h.absoluteValue
    }

    fun containsMention(rawContent: String, nickname: String): Boolean {
        if (nickname.isBlank()) return false
        val escaped = Regex.escape(nickname)
        val regex = Regex("(?<![A-Za-z0-9_\\-])$escaped(?![A-Za-z0-9_\\-])", RegexOption.IGNORE_CASE)
        return regex.containsMatchIn(stripFormatting(rawContent))
    }
}
