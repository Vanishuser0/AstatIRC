package app.astat.irc.core.data.translate

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Ported from NagramX UrlNormalizer: normalizes user-entered OpenAI-compatible base URLs
 * by adding https:// when missing, stripping trailing slashes, and removing /chat/completions.
 */
object LlmUrlNormalizer {

    private const val HTTP_PREFIX = "http://"
    private const val HTTPS_PREFIX = "https://"
    private const val COMPLETIONS_SUFFIX = "/chat/completions"

    fun normalizeBaseUrl(url: String?): String {
        if (url == null) return ""
        var normalized = url.trim()
        if (normalized.isEmpty()) return ""

        if (!normalized.startsWith(HTTP_PREFIX, ignoreCase = true) &&
            !normalized.startsWith(HTTPS_PREFIX, ignoreCase = true)
        ) {
            normalized = HTTPS_PREFIX + normalized
        }

        while (normalized.endsWith("/")) {
            normalized = normalized.dropLast(1)
        }

        if (normalized.endsWith(COMPLETIONS_SUFFIX, ignoreCase = true)) {
            normalized = normalized.dropLast(COMPLETIONS_SUFFIX.length)
            while (normalized.endsWith("/")) {
                normalized = normalized.dropLast(1)
            }
        }
        return normalized
    }

    fun isValidBaseUrl(url: String?): Boolean {
        val normalized = normalizeBaseUrl(url)
        if (normalized.isEmpty()) return true
        val parsed = normalized.toHttpUrlOrNull() ?: return false
        if (parsed.host.isBlank()) return false
        return parsed.scheme.equals("http", ignoreCase = true) ||
            parsed.scheme.equals("https", ignoreCase = true)
    }
}
