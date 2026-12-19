package app.astat.irc.core.database.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.astat.irc.core.model.AccentPreset
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.DnsResolverMode
import app.astat.irc.core.model.KeepAlivePolicy
import app.astat.irc.core.model.LocalNameOverrides
import app.astat.irc.core.model.MediaPrivacyPolicy
import app.astat.irc.core.model.MessageFilterPreferences
import app.astat.irc.core.model.MessageLayoutMode
import app.astat.irc.core.model.ThemeMode
import app.astat.irc.core.model.TranslationPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.relayDataStore: DataStore<Preferences> by preferencesDataStore(name = "astat_preferences")

@Singleton
class PreferencesStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val MESSAGE_LAYOUT = stringPreferencesKey("message_layout")
        val MEDIA_PRIVACY = stringPreferencesKey("media_privacy")
        val KEEP_ALIVE = stringPreferencesKey("keep_alive")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val DEFAULT_NICK = stringPreferencesKey("default_nick")
        val HAS_SEEDED_DEMO_SANDBOX = booleanPreferencesKey("has_seeded_demo_sandbox")
        val TRANSLATION_PREFS_JSON = stringPreferencesKey("translation_prefs_json")
        val ZALGO_FILTER = booleanPreferencesKey("zalgo_filter")
        val PANGU_ON_SEND = booleanPreferencesKey("pangu_on_send")
        val HIDE_KEYBOARD_ON_SCROLL = booleanPreferencesKey("hide_keyboard_on_scroll")
        val CONFIRM_BEFORE_OPEN_LINK = booleanPreferencesKey("confirm_before_open_link")
        val CONFIRM_BEFORE_SEND_COMMAND = booleanPreferencesKey("confirm_before_send_command")
        val COMPOSER_HINT_USE_CHANNEL_NAME = booleanPreferencesKey("composer_hint_use_channel_name")
        val REMEMBER_CLICKED_REPLIES = booleanPreferencesKey("remember_clicked_replies")
        val HARMONIZE_NICK_COLORS = booleanPreferencesKey("harmonize_nick_colors")
        val DNS_RESOLVER_MODE = stringPreferencesKey("dns_resolver_mode")
        val CUSTOM_DOH_URLS = stringPreferencesKey("custom_doh_urls")
        val PREFER_IPV6 = booleanPreferencesKey("prefer_ipv6")
        val MESSAGE_FILTERS_JSON = stringPreferencesKey("message_filters_json")
        val LOCAL_NAME_OVERRIDES_JSON = stringPreferencesKey("local_name_overrides_json")
        val RECENT_CHANNELS_JSON = stringPreferencesKey("recent_channels_json")
    }

    val preferences: Flow<AppPreferences> = context.relayDataStore.data.map { prefs ->
        decodeAppPreferences(prefs)
    }

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        context.relayDataStore.edit { prefs ->
            val current = decodeAppPreferences(prefs)
            val next = transform(current)
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.DYNAMIC_COLOR] = next.dynamicColorEnabled
            prefs[Keys.ACCENT_PRESET] = next.accentPreset.name
            prefs[Keys.MESSAGE_LAYOUT] = next.messageLayoutMode.name
            prefs[Keys.MEDIA_PRIVACY] = next.mediaPrivacyPolicy.name
            prefs[Keys.KEEP_ALIVE] = next.keepAlivePolicy.name
            prefs[Keys.REDUCE_MOTION] = next.reduceMotionOverride
            prefs[Keys.DEFAULT_NICK] = next.defaultNickname
            prefs[Keys.HAS_SEEDED_DEMO_SANDBOX] = next.hasSeededDemoSandbox
            prefs[Keys.TRANSLATION_PREFS_JSON] = jsonCodec.encodeToString(next.translation)
            prefs[Keys.ZALGO_FILTER] = next.zalgoFilterEnabled
            prefs[Keys.PANGU_ON_SEND] = next.panguOnSendEnabled
            prefs[Keys.HIDE_KEYBOARD_ON_SCROLL] = next.hideKeyboardOnScroll
            prefs[Keys.CONFIRM_BEFORE_OPEN_LINK] = next.confirmBeforeOpenLink
            prefs[Keys.CONFIRM_BEFORE_SEND_COMMAND] = next.confirmBeforeSendCommand
            prefs[Keys.COMPOSER_HINT_USE_CHANNEL_NAME] = next.composerHintUseChannelName
            prefs[Keys.REMEMBER_CLICKED_REPLIES] = next.rememberClickedReplies
            prefs[Keys.HARMONIZE_NICK_COLORS] = next.harmonizeNickColors
            prefs[Keys.DNS_RESOLVER_MODE] = next.dnsResolverMode.name
            prefs[Keys.CUSTOM_DOH_URLS] = next.customDohUrls
            prefs[Keys.PREFER_IPV6] = next.preferIpv6
            prefs[Keys.MESSAGE_FILTERS_JSON] = jsonCodec.encodeToString(next.messageFilters)
            prefs[Keys.LOCAL_NAME_OVERRIDES_JSON] = jsonCodec.encodeToString(next.localNameOverrides)
            prefs[Keys.RECENT_CHANNELS_JSON] = jsonCodec.encodeToString(next.recentChannelIds)
        }
    }

    private fun decodeAppPreferences(prefs: Preferences): AppPreferences {
        val translation = prefs[Keys.TRANSLATION_PREFS_JSON]?.let { raw ->
            runCatching { jsonCodec.decodeFromString<TranslationPreferences>(raw) }.getOrNull()
        } ?: TranslationPreferences()
        val messageFilters = prefs[Keys.MESSAGE_FILTERS_JSON]?.let { raw ->
            runCatching { jsonCodec.decodeFromString<MessageFilterPreferences>(raw) }.getOrNull()
        } ?: MessageFilterPreferences()
        val localNameOverrides = prefs[Keys.LOCAL_NAME_OVERRIDES_JSON]?.let { raw ->
            runCatching { jsonCodec.decodeFromString<LocalNameOverrides>(raw) }.getOrNull()
        } ?: LocalNameOverrides()
        val recentChannels = prefs[Keys.RECENT_CHANNELS_JSON]?.let { raw ->
            runCatching { jsonCodec.decodeFromString<List<String>>(raw) }.getOrNull()
        } ?: emptyList()

        return AppPreferences(
            themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: true,
            accentPreset = enumOrDefault(prefs[Keys.ACCENT_PRESET], AccentPreset.OCEAN_INDIGO),
            messageLayoutMode = enumOrDefault(prefs[Keys.MESSAGE_LAYOUT], MessageLayoutMode.MODERN_BUBBLE),
            mediaPrivacyPolicy = enumOrDefault(prefs[Keys.MEDIA_PRIVACY], MediaPrivacyPolicy.TRUSTED_HTTPS_ONLY),
            keepAlivePolicy = enumOrDefault(prefs[Keys.KEEP_ALIVE], KeepAlivePolicy.SMART_DUAL),
            reduceMotionOverride = prefs[Keys.REDUCE_MOTION] ?: false,
            defaultNickname = prefs[Keys.DEFAULT_NICK]?.takeIf { it.isNotBlank() } ?: "AstatUser",
            hasSeededDemoSandbox = prefs[Keys.HAS_SEEDED_DEMO_SANDBOX] ?: false,
            translation = translation,
            zalgoFilterEnabled = prefs[Keys.ZALGO_FILTER] ?: false,
            panguOnSendEnabled = prefs[Keys.PANGU_ON_SEND] ?: false,
            hideKeyboardOnScroll = prefs[Keys.HIDE_KEYBOARD_ON_SCROLL] ?: true,
            confirmBeforeOpenLink = prefs[Keys.CONFIRM_BEFORE_OPEN_LINK] ?: false,
            confirmBeforeSendCommand = prefs[Keys.CONFIRM_BEFORE_SEND_COMMAND] ?: false,
            composerHintUseChannelName = prefs[Keys.COMPOSER_HINT_USE_CHANNEL_NAME] ?: true,
            rememberClickedReplies = prefs[Keys.REMEMBER_CLICKED_REPLIES] ?: true,
            harmonizeNickColors = prefs[Keys.HARMONIZE_NICK_COLORS] ?: true,
            dnsResolverMode = enumOrDefault(prefs[Keys.DNS_RESOLVER_MODE], DnsResolverMode.SYSTEM),
            customDohUrls = prefs[Keys.CUSTOM_DOH_URLS] ?: "",
            preferIpv6 = prefs[Keys.PREFER_IPV6] ?: false,
            messageFilters = messageFilters,
            localNameOverrides = localNameOverrides,
            recentChannelIds = recentChannels,
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}
