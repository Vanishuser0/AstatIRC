package app.astat.irc.core.model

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
)
