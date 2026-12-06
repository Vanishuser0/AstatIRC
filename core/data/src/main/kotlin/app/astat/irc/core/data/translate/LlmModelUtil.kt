package app.astat.irc.core.data.translate

import app.astat.irc.core.model.LlmPreset
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

/**
 * Ported from risin42/NagramX (`llm/utils/ModelUtil.kt`) using kotlinx.serialization.json.
 * Provides model capability detection, reasoning-effort suppression for low-latency chat translation,
 * non-text-model filtering, OpenRouter `:free` prioritization, and `<think>` block stripping.
 */
object LlmModelUtil {

    val VERTEX_DEFAULT_MODELS: List<String> = listOf(
        "gemini-2.5-flash-lite",
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-3.1-flash-lite",
        "gemini-3.5-flash-lite",
        "gemini-3.5-flash",
    )

    private val nonTextGenerationModelKeywords = listOf(
        "-live-",
        "-research",
        "-search",
        "aqa",
        "asr-",
        "audio",
        "bge-",
        "chirp-",
        "computer-use",
        "csm-",
        "dall-e",
        "deepgram",
        "e5-",
        "embed",
        "embedding",
        "flux",
        "gemini-omni",
        "gte-",
        "hailuo",
        "i2v",
        "image",
        "imagen",
        "imagine",
        "kling-v",
        "kokoro-",
        "krea-",
        "lyria",
        "minilm-",
        "moderation",
        "orpheus-",
        "parakeet-",
        "perplexity",
        "r2v",
        "realtime",
        "recraft",
        "rerank",
        "robotics",
        "runway",
        "seedance",
        "seedream",
        "sentence-transformers",
        "sora",
        "speech",
        "stt",
        "t2v",
        "transcri",
        "tts",
        "veo-",
        "video",
        "voice",
        "voyage",
        "wan-",
        "whisper",
        "zonos",
    )

    private val thinkBlockRegex = Regex("""<(?:think|thought)>[\s\S]*?</(?:think|thought)>""", RegexOption.IGNORE_CASE)
    private val unclosedThinkPrefixRegex = Regex("""^\s*<(?:think|thought)>[\s\S]*$""", RegexOption.IGNORE_CASE)

    fun getBaseModelName(model: String?): String {
        if (model.isNullOrBlank()) return ""
        return model.trim().substringAfterLast('/').lowercase(Locale.ROOT)
    }

    fun isTextGenerationModel(model: String?): Boolean {
        if (model.isNullOrBlank()) return true
        val normalized = model.trim().lowercase(Locale.ROOT)
        return nonTextGenerationModelKeywords.none { normalized.contains(it) }
    }

    fun isGeminiLegacy(model: String?): Boolean {
        val base = getBaseModelName(model)
        return base.startsWith("gemini-2") || base.startsWith("gemini-3-") || base.startsWith("gemini-3.1")
    }

    fun isDeepSeekV4(model: String?): Boolean =
        getBaseModelName(model).startsWith("deepseek-v4")

    fun isNonReasoningModel(model: String?): Boolean {
        val base = getBaseModelName(model)
        return (base.startsWith("gpt-5") && (base.contains("instant") || base.contains("chat"))) ||
            base.contains("non-reasoning")
    }

    fun supportsTemperature(model: String?, preset: LlmPreset = LlmPreset.CUSTOM): Boolean {
        if (preset == LlmPreset.GOOGLE_VERTEX) return false
        val base = getBaseModelName(model)
        if (base.startsWith("o1") || base.startsWith("o3") || base.startsWith("o4")) return false
        return !base.startsWith("gpt-5") && (!base.startsWith("gemini") || isGeminiLegacy(model))
    }

    fun getReasoningEffort(model: String?): String {
        val base = getBaseModelName(model)
        return when {
            base.startsWith("gpt-oss") -> "low"
            base.startsWith("gpt-5.") -> "none"
            base.startsWith("gpt-5") -> "minimal"
            base.startsWith("o1") || base.startsWith("o3") || base.startsWith("o4") -> "low"
            base.startsWith("gemini") && base.contains("pro") -> "low"
            base.startsWith("gemini") && base.contains("flash-lite") && !isGeminiLegacy(model) -> "minimal"
            base.startsWith("gemini") && (base.endsWith("latest") || !isGeminiLegacy(model)) -> "low"
            base.contains("gemma4") || base.contains("gemma-4") -> "minimal"
            base.startsWith("grok-4") -> "low"
            base.startsWith("glm-5.3") -> "low"
            else -> "none"
        }
    }

    fun buildGeminiThinkingConfig(model: String?): JsonObject {
        val base = getBaseModelName(model)
        if (base.startsWith("gemini-2")) {
            return buildJsonObject {
                put("thinkingBudget", if (base.contains("pro")) 128 else 0)
            }
        }
        val level = when {
            base.contains("flash-latest") -> "LOW"
            base.startsWith("gemini-3") && (base.contains("pro") || base.startsWith("gemini-3.7")) -> "LOW"
            base.startsWith("gemini-3") || base.contains("gemma4") || base.contains("gemma-4") -> "MINIMAL"
            else -> "LOW"
        }
        return buildJsonObject {
            put("thinkingLevel", level)
        }
    }

    fun applyOpenAiReasoningParameters(
        builder: JsonObjectBuilder,
        preset: LlmPreset,
        baseUrl: String,
        model: String,
    ) {
        if (isNonReasoningModel(model)) return
        val normalizedUrl = baseUrl.trim().lowercase(Locale.ROOT)
        val isOpenRouter = preset == LlmPreset.OPENROUTER || normalizedUrl.contains("openrouter.ai")
        val isVercel = preset == LlmPreset.VERCEL_AI_GATEWAY || normalizedUrl.contains("ai-gateway.vercel.sh")
        val effort = getReasoningEffort(model)

        when {
            isOpenRouter -> {
                builder.put(
                    "reasoning",
                    buildJsonObject {
                        put("effort", effort)
                    },
                )
            }
            isVercel -> {
                val modelProvider = model.trim().substringBefore('/', "").lowercase(Locale.ROOT)
                builder.put(
                    "providerOptions",
                    buildJsonObject {
                        put("gateway", buildJsonObject { put("sort", "ttft") })
                        if (modelProvider == "deepseek" && isDeepSeekV4(model)) {
                            put(
                                "deepseek",
                                buildJsonObject {
                                    put("thinking", buildJsonObject { put("type", "disabled") })
                                },
                            )
                        }
                    },
                )
                if (!(modelProvider == "deepseek" && isDeepSeekV4(model))) {
                    builder.put("reasoning", buildJsonObject { put("effort", effort) })
                }
            }
            isDeepSeekV4(model) -> {
                builder.put("thinking", buildJsonObject { put("type", "disabled") })
            }
            shouldEmitReasoningEffort(model) -> {
                builder.put("reasoning_effort", effort)
            }
        }
    }

    private fun shouldEmitReasoningEffort(model: String): Boolean {
        val base = getBaseModelName(model)
        return base.startsWith("gpt-5") ||
            base.startsWith("gpt-oss") ||
            base.startsWith("o1") ||
            base.startsWith("o3") ||
            base.startsWith("o4") ||
            base.startsWith("gemini-2.5") ||
            base.startsWith("gemini-3") ||
            base.startsWith("grok-4") ||
            base.contains("gemma4") ||
            base.contains("gemma-4")
    }

    fun isOpenRouterFreeModel(modelId: String?): Boolean =
        !modelId.isNullOrBlank() && modelId.trim().endsWith(":free", ignoreCase = true)

    fun sortModelsForPreset(preset: LlmPreset, models: List<String>): List<String> {
        if (preset == LlmPreset.GOOGLE_VERTEX) return models
        return if (preset == LlmPreset.OPENROUTER) {
            models.sortedWith(
                compareByDescending<String> { isOpenRouterFreeModel(it) }
                    .thenBy { it.lowercase(Locale.ROOT) },
            )
        } else {
            models.sortedBy { it.lowercase(Locale.ROOT) }
        }
    }

    fun stripThinkingAndWrapper(raw: String): String {
        var cleaned = thinkBlockRegex.replace(raw, "").trim()
        if (cleaned.isEmpty() && unclosedThinkPrefixRegex.matches(raw)) {
            cleaned = raw.substringAfter("</think>", "").trim()
        }
        return cleaned
            .removePrefix("<TEXT>")
            .removeSuffix("</TEXT>")
            .trim()
    }
}
