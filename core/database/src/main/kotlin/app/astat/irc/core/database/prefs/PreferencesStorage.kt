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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.relayDataStore: DataStore<Preferences> by preferencesDataStore(name = "astat_preferences")

@Singleton
class PreferencesStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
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
    }

    val preferences: Flow<AppPreferences> = context.relayDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: true,
            accentPreset = enumOrDefault(prefs[Keys.ACCENT_PRESET], AccentPreset.OCEAN_INDIGO),
            messageLayoutMode = enumOrDefault(prefs[Keys.MESSAGE_LAYOUT], MessageLayoutMode.MODERN_BUBBLE),
            mediaPrivacyPolicy = enumOrDefault(prefs[Keys.MEDIA_PRIVACY], MediaPrivacyPolicy.TRUSTED_HTTPS_ONLY),
            keepAlivePolicy = enumOrDefault(prefs[Keys.KEEP_ALIVE], KeepAlivePolicy.SMART_DUAL),
            reduceMotionOverride = prefs[Keys.REDUCE_MOTION] ?: false,
            defaultNickname = prefs[Keys.DEFAULT_NICK]?.takeIf { it.isNotBlank() } ?: "AstatUser",
            hasSeededDemoSandbox = prefs[Keys.HAS_SEEDED_DEMO_SANDBOX] ?: false,
        )
    }

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        context.relayDataStore.edit { prefs ->
            val current = AppPreferences(
                themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
                dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: true,
                accentPreset = enumOrDefault(prefs[Keys.ACCENT_PRESET], AccentPreset.OCEAN_INDIGO),
                messageLayoutMode = enumOrDefault(prefs[Keys.MESSAGE_LAYOUT], MessageLayoutMode.MODERN_BUBBLE),
                mediaPrivacyPolicy = enumOrDefault(prefs[Keys.MEDIA_PRIVACY], MediaPrivacyPolicy.TRUSTED_HTTPS_ONLY),
                keepAlivePolicy = enumOrDefault(prefs[Keys.KEEP_ALIVE], KeepAlivePolicy.SMART_DUAL),
                reduceMotionOverride = prefs[Keys.REDUCE_MOTION] ?: false,
                defaultNickname = prefs[Keys.DEFAULT_NICK] ?: "AstatUser",
                hasSeededDemoSandbox = prefs[Keys.HAS_SEEDED_DEMO_SANDBOX] ?: false,
            )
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
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}
