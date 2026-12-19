package app.astat.irc.core.irc.filter

import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.MessageFilterPreferences
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.RegexFilterRule
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * Multi-tier regex content filter & local ShadowBan engine modeled after
 * NagramX's `AyuFilter`:
 * - ShadowBan (nick-level local ignore, case-insensitive)
 * - Per-channel regex filters
 * - Global shared regex filters (respecting per-channel exclusion & DM toggle)
 * - Precompiled [Pattern] cache + per-channel bounded LRU match cache (1000 entries)
 * - Never hides own messages (`isMine`) or protocol `SYSTEM` messages
 */
class MessageFilterEngine {

    private val lock = Any()

    @Volatile
    private var lastPrefsSnapshot: MessageFilterPreferences? = null

    @Volatile
    private var compiledShared: List<Pattern> = emptyList()

    @Volatile
    private var compiledByChannel: Map<String, List<Pattern>> = emptyMap()

    @Volatile
    private var shadowBannedLower: Set<String> = emptySet()

    private val perChannelCache = ConcurrentHashMap<String, LinkedHashMap<String, Boolean>>()

    fun invalidate() {
        synchronized(lock) {
            lastPrefsSnapshot = null
            compiledShared = emptyList()
            compiledByChannel = emptyMap()
            shadowBannedLower = emptySet()
            perChannelCache.clear()
        }
    }

    fun isFiltered(
        channelId: String,
        isDirectMessage: Boolean,
        message: ChatMessage,
        prefs: MessageFilterPreferences,
    ): Boolean {
        if (!prefs.enabled) return false
        if (message.isMine || message.kind == MessageKind.SYSTEM) return false

        ensureCompiled(prefs)

        val senderLower = message.senderNick.trim().lowercase()
        if (senderLower.isNotEmpty() && senderLower in shadowBannedLower) {
            return true
        }

        val channelCache = perChannelCache.computeIfAbsent(channelId) {
            object : LinkedHashMap<String, Boolean>(128, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
                    size > PER_CHANNEL_CACHE_LIMIT
            }
        }
        val cacheKey = "${message.id}:${message.rawContent.hashCode()}"
        synchronized(channelCache) {
            channelCache[cacheKey]?.let { return it }
        }

        val plainText = IrcTextFormatter.stripFormatting(message.rawContent)
        val matched = evaluatePatterns(channelId, isDirectMessage, plainText, prefs)

        synchronized(channelCache) {
            channelCache[cacheKey] = matched
        }
        return matched
    }

    fun filterMessages(
        channelId: String,
        isDirectMessage: Boolean,
        messages: List<ChatMessage>,
        prefs: MessageFilterPreferences,
    ): List<ChatMessage> {
        if (!prefs.enabled) return messages
        return messages.filterNot { isFiltered(channelId, isDirectMessage, it, prefs) }
    }

    private fun evaluatePatterns(
        channelId: String,
        isDirectMessage: Boolean,
        text: String,
        prefs: MessageFilterPreferences,
    ): Boolean {
        if (text.isEmpty()) return false

        // 1. Per-channel rules always apply to their target channel
        val channelPatterns = compiledByChannel[channelId].orEmpty()
        for (pattern in channelPatterns) {
            if (pattern.matcher(text).find()) return true
        }

        // 2. Shared global rules respect DM toggle and per-channel exclusions
        if (isDirectMessage && !prefs.enableInDirectMessages) return false
        if (channelId in prefs.excludedChannelIds) return false

        for (pattern in compiledShared) {
            if (pattern.matcher(text).find()) return true
        }
        return false
    }

    private fun ensureCompiled(prefs: MessageFilterPreferences) {
        if (lastPrefsSnapshot == prefs) return
        synchronized(lock) {
            if (lastPrefsSnapshot == prefs) return
            compiledShared = prefs.sharedRules.mapNotNull(::compileRule)
            compiledByChannel = prefs.channelRules.associate { entry ->
                entry.channelId to entry.rules.mapNotNull(::compileRule)
            }
            shadowBannedLower = prefs.shadowBannedNicks
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .toSet()
            perChannelCache.clear()
            lastPrefsSnapshot = prefs
        }
    }

    private fun compileRule(rule: RegexFilterRule): Pattern? {
        if (!rule.enabled || rule.pattern.isBlank()) return null
        val flags = if (rule.caseInsensitive) {
            Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE
        } else {
            0
        }
        return runCatching { Pattern.compile(rule.pattern, flags) }.getOrNull()
    }

    companion object {
        private const val PER_CHANNEL_CACHE_LIMIT = 1_000

        /**
         * Returns `null` if [pattern] is a valid Java regex, or an error description otherwise.
         */
        fun validateRegex(pattern: String): String? {
            if (pattern.isBlank()) return "Pattern cannot be empty"
            return try {
                Pattern.compile(pattern)
                null
            } catch (e: PatternSyntaxException) {
                e.description ?: e.message ?: "Invalid regular expression"
            }
        }
    }
}
