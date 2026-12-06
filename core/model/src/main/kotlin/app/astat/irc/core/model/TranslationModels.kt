package app.astat.irc.core.model

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class TranslationProvider {
    GOOGLE,
    MICROSOFT_BING,
    DEEPL,
    YANDEX,
    LINGO_CLOUD,
    TRANSMART,
    LLM,
    ;

    fun displayName(): String = when (this) {
        GOOGLE -> "Google Translate"
        MICROSOFT_BING -> "Microsoft Bing"
        DEEPL -> "DeepL"
        YANDEX -> "Yandex"
        LINGO_CLOUD -> "LingoCloud"
        TRANSMART -> "TranSmart"
        LLM -> "AI / LLM"
    }
}

@Serializable
enum class BilingualDisplayMode {
    REPLACE,
    MANUAL_ONLY,
    ALWAYS,
}

@Serializable
enum class LlmPreset(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
) {
    CUSTOM("Custom", "https://api.openai.com/v1", "gpt-4o-mini"),
    OPENAI("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
    GOOGLE_AI_STUDIO(
        "Gemini",
        "https://generativelanguage.googleapis.com/v1beta/openai",
        "gemini-2.5-flash",
    ),
    DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
    GROQ("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
    XAI("xAI", "https://api.x.ai/v1", "grok-3-mini"),
    CEREBRAS("Cerebras", "https://api.cerebras.ai/v1", "llama-3.3-70b"),
    OLLAMA_CLOUD("Ollama", "https://ollama.com/v1", "qwen2.5:14b"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1", "google/gemini-2.0-flash-001"),
    VERCEL_AI_GATEWAY("Vercel AI", "https://ai-gateway.vercel.sh/v1", "openai/gpt-4o-mini"),
}

@Serializable
data class TranslationPreferences(
    val enabled: Boolean = true,
    val provider: TranslationProvider = TranslationProvider.GOOGLE,
    val targetLanguage: String = "",
    val defaultInputLanguage: String = "en",
    val doNotTranslateLanguages: Set<String> = emptySet(),
    val preferredTargetLanguages: List<String> = listOf("zh-CN", "en", "ja", "ko"),
    val bilingualMode: BilingualDisplayMode = BilingualDisplayMode.ALWAYS,
    val autoTranslateChannels: Set<String> = emptySet(),
    val perChannelInputLang: Map<String, String> = emptyMap(),
    val googleCloudApiKey: String = "",
    val deepLApiKey: String = "",
    val llmPreset: LlmPreset = LlmPreset.DEEPSEEK,
    val llmCustomBaseUrl: String = "",
    val llmApiKeysByPreset: Map<String, String> = emptyMap(),
    val llmModelsByPreset: Map<String, String> = emptyMap(),
    val llmSystemPrompt: String = "",
    val llmUserPrompt: String = "",
    val llmTemperature: Float = 0.3f,
    val llmUseContext: Boolean = true,
    val llmContextSize: Int = 5,
    val llmFallbackToGoogle: Boolean = true,
) {
    fun effectiveTargetLanguage(systemLocale: Locale = Locale.getDefault()): String {
        val explicit = targetLanguage.trim()
        if (explicit.isNotEmpty()) return explicit
        return if (systemLocale.country.isNullOrBlank()) {
            systemLocale.language.ifBlank { "en" }
        } else {
            "${systemLocale.language}-${systemLocale.country}"
        }
    }

    fun inputLanguageForChannel(channelId: String): String =
        perChannelInputLang[channelId]?.takeIf { it.isNotBlank() }
            ?: defaultInputLanguage.ifBlank { "en" }

    fun effectiveLlmBaseUrl(): String = if (llmPreset == LlmPreset.CUSTOM) {
        llmCustomBaseUrl.trim().ifBlank { llmPreset.defaultBaseUrl }
    } else {
        llmPreset.defaultBaseUrl
    }

    fun effectiveLlmModel(): String =
        llmModelsByPreset[llmPreset.name]?.trim()?.takeIf { it.isNotEmpty() }
            ?: llmPreset.defaultModel

    fun savedLlmApiKeys(preset: LlmPreset = llmPreset): String =
        llmApiKeysByPreset[preset.name].orEmpty()

    fun llmApiKeyList(preset: LlmPreset = llmPreset): List<String> =
        savedLlmApiKeys(preset)
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun isLlmConfigured(): Boolean = llmApiKeyList().isNotEmpty()

    fun providerDisplayTag(): String = when (provider) {
        TranslationProvider.GOOGLE -> if (googleCloudApiKey.isNotBlank()) "Google Cloud" else "Google"
        TranslationProvider.MICROSOFT_BING -> "Bing"
        TranslationProvider.DEEPL -> "DeepL"
        TranslationProvider.YANDEX -> "Yandex"
        TranslationProvider.LINGO_CLOUD -> "LingoCloud"
        TranslationProvider.TRANSMART -> "TranSmart"
        TranslationProvider.LLM -> llmPreset.displayName
    }
}

enum class TranslationStatus {
    LOADING,
    SUCCESS,
    ERROR,
}

data class MessageTranslationState(
    val status: TranslationStatus,
    val translatedText: String? = null,
    val providerLabel: String = "",
    val targetLang: String = "",
    val isManual: Boolean = true,
    val errorMessage: String? = null,
)

data class LlmTestResult(
    val success: Boolean,
    val httpCode: Int,
    val durationMs: Long,
    val output: String,
)
