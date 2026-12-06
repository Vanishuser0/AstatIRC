package app.astat.irc.core.data.translate

data class ProtectedTranslationText(
    val maskedText: String,
    val tokens: Map<String, String>,
)

/**
 * Preserves IRC-specific artifacts (fenced code blocks, inline code spans, URLs, #channels)
 * across machine-translation engines using opaque `[[Tn]]` placeholders.
 */
object IrcTranslationTokenProtector {

    private val tokenPattern = Regex(
        """```[\s\S]*?```|`[^`\n]+`|https?://[^\s<>()]+|(?:^|(?<=\s))[#&][A-Za-z0-9._-]{2,}""",
    )

    fun protect(text: String): ProtectedTranslationText {
        if (text.isEmpty()) return ProtectedTranslationText(text, emptyMap())
        val tokens = linkedMapOf<String, String>()
        var idx = 0
        val masked = tokenPattern.replace(text) { match ->
            val placeholder = "[[T${idx++}]]"
            tokens[placeholder] = match.value
            placeholder
        }
        return ProtectedTranslationText(maskedText = masked, tokens = tokens)
    }

    fun restore(translated: String, tokens: Map<String, String>): String {
        if (tokens.isEmpty()) return translated
        var result = translated
        for ((placeholder, original) in tokens) {
            result = result.replace(placeholder, original)
        }
        return result
    }
}
