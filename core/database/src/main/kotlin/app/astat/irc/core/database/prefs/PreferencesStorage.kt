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
import app.astat.irc.core.model.KeepAlivePolicy
import app.astat.irc.core.model.MediaPrivacyPolicy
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
    private val translationJson = Json {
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
            prefs[Keys.TRANSLATION_PREFS_JSON] = translationJson.encodeToString(next.translation)
        }
    }

    private fun decodeAppPreferences(prefs: Preferences): AppPreferences {
        val translation = prefs[Keys.TRANSLATION_PREFS_JSON]?.let { raw ->
            runCatching { translationJson.decodeFromString<TranslationPreferences>(raw) }.getOrNull()
        } ?: TranslationPreferences()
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
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}
