package app.astat.irc.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AccentPreset {
    OCEAN_INDIGO,
    EMERALD_TEAL,
    CORAL_BLUSH,
    AMBER_SUN,
    MONO_SLATE,
}

enum class MessageLayoutMode {
    MODERN_BUBBLE,
    COMMUNITY_STREAM,
}

enum class MediaPrivacyPolicy {
    TRUSTED_HTTPS_ONLY,
    ALWAYS_AUTO,
    MANUAL_CLICK_ONLY,
}

enum class KeepAlivePolicy {
    SMART_DUAL,
    ALWAYS_FOREGROUND,
    ON_DEMAND_BOUNCER,
}

@Serializable
enum class DnsResolverMode {
    SYSTEM,
    BUILTIN_DOH,
    CUSTOM_DOH,
}

@Serializable
data class RegexFilterRule(
    val id: String = UUID.randomUUID().toString(),
    val pattern: String,
    val caseInsensitive: Boolean = true,
    val enabled: Boolean = true,
)

@Serializable
data class ChannelRegexFilters(
    val channelId: String,
    val rules: List<RegexFilterRule> = emptyList(),
)

@Serializable
data class MessageFilterPreferences(
    val enabled: Boolean = false,
    val enableInDirectMessages: Boolean = false,
    val sharedRules: List<RegexFilterRule> = emptyList(),
    val channelRules: List<ChannelRegexFilters> = emptyList(),
    val excludedChannelIds: Set<String> = emptySet(),
    val shadowBannedNicks: Set<String> = emptySet(),
) {
    fun rulesForChannel(channelId: String): List<RegexFilterRule> =
        channelRules.firstOrNull { it.channelId == channelId }?.rules.orEmpty()

    fun isChannelExcluded(channelId: String): Boolean = channelId in excludedChannelIds

    fun isShadowBanned(nick: String): Boolean {
        val normalized = nick.trim().lowercase()
        if (normalized.isEmpty()) return false
        return shadowBannedNicks.any { it.trim().equals(normalized, ignoreCase = true) }
    }

    fun activeRuleCount(): Int =
        sharedRules.count { it.enabled } +
            channelRules.sumOf { entry -> entry.rules.count { it.enabled } } +
            shadowBannedNicks.size

    fun exportJson(): String = FILTER_JSON.encodeToString(this)

    companion object {
        private val FILTER_JSON = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }

        fun importJson(raw: String): Result<MessageFilterPreferences> = runCatching {
            val decoded = FILTER_JSON.decodeFromString<MessageFilterPreferences>(raw.trim())
            val sanitizedShared = decoded.sharedRules.filter { it.pattern.isNotBlank() }
            val sanitizedChannel = decoded.channelRules
                .map { entry -> entry.copy(rules = entry.rules.filter { it.pattern.isNotBlank() }) }
                .filter { it.channelId.isNotBlank() && it.rules.isNotEmpty() }
            val sanitizedNicks = decoded.shadowBannedNicks
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .toSet()
            decoded.copy(
                sharedRules = sanitizedShared,
                channelRules = sanitizedChannel,
                shadowBannedNicks = sanitizedNicks,
            )
        }
    }
}

@Serializable
data class LocalNameOverrides(
    val channelAliases: Map<String, String> = emptyMap(),
    val nickAliases: Map<String, String> = emptyMap(),
) {
    fun channelAliasOrNull(channelId: String): String? =
        channelAliases[channelId]?.trim()?.takeIf { it.isNotEmpty() }

    fun channelDisplayName(channelId: String, fallbackTarget: String): String =
        channelAliasOrNull(channelId) ?: fallbackTarget

    fun nickAliasOrNull(serverId: String, nick: String): String? =
        nickAliases[nickKey(serverId, nick)]?.trim()?.takeIf { it.isNotEmpty() }

    fun nickDisplayName(serverId: String, nick: String): String =
        nickAliasOrNull(serverId, nick) ?: nick

    fun totalCount(): Int = channelAliases.size + nickAliases.size

    companion object {
        fun nickKey(serverId: String, nick: String): String =
            "$serverId::${nick.trim().lowercase()}"
    }
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    val accentPreset: AccentPreset = AccentPreset.OCEAN_INDIGO,
    val messageLayoutMode: MessageLayoutMode = MessageLayoutMode.MODERN_BUBBLE,
    val mediaPrivacyPolicy: MediaPrivacyPolicy = MediaPrivacyPolicy.TRUSTED_HTTPS_ONLY,
    val keepAlivePolicy: KeepAlivePolicy = KeepAlivePolicy.SMART_DUAL,
    val reduceMotionOverride: Boolean = false,
    val defaultNickname: String = "AstatUser",
    val hasSeededDemoSandbox: Boolean = false,
    val translation: TranslationPreferences = TranslationPreferences(),
    val zalgoFilterEnabled: Boolean = false,
    val panguOnSendEnabled: Boolean = false,
    val hideKeyboardOnScroll: Boolean = true,
    val confirmBeforeOpenLink: Boolean = false,
    val confirmBeforeSendCommand: Boolean = false,
    val composerHintUseChannelName: Boolean = true,
    val rememberClickedReplies: Boolean = true,
    val harmonizeNickColors: Boolean = true,
    val dnsResolverMode: DnsResolverMode = DnsResolverMode.SYSTEM,
    val customDohUrls: String = "",
    val preferIpv6: Boolean = false,
    val messageFilters: MessageFilterPreferences = MessageFilterPreferences(),
    val localNameOverrides: LocalNameOverrides = LocalNameOverrides(),
    val recentChannelIds: List<String> = emptyList(),
)
