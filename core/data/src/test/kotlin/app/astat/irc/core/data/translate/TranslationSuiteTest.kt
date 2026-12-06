package app.astat.irc.core.data.translate

import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.model.FormattedSpan
import app.astat.irc.core.model.LlmPreset
import app.astat.irc.core.model.TranslationPreferences
import app.astat.irc.core.model.TranslationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Locale

class TranslationSuiteTest {

    @Test
    fun `LlmUrlNormalizer adds https strips trailing slashes and chat completions suffix`() {
        assertThat(LlmUrlNormalizer.normalizeBaseUrl("api.openai.com/v1/"))
            .isEqualTo("https://api.openai.com/v1")
        assertThat(LlmUrlNormalizer.normalizeBaseUrl("https://api.deepseek.com/v1/chat/completions"))
            .isEqualTo("https://api.deepseek.com/v1")
        assertThat(LlmUrlNormalizer.normalizeBaseUrl("http://localhost:11434/v1///chat/completions/"))
            .isEqualTo("http://localhost:11434/v1")
        assertThat(LlmUrlNormalizer.normalizeBaseUrl("   ")).isEmpty()

        assertThat(LlmUrlNormalizer.isValidBaseUrl("https://openrouter.ai/api/v1")).isTrue()
        assertThat(LlmUrlNormalizer.isValidBaseUrl("http://127.0.0.1:8080/v1")).isTrue()
        assertThat(LlmUrlNormalizer.isValidBaseUrl("")).isTrue()
        assertThat(LlmUrlNormalizer.isValidBaseUrl("https://")).isFalse()
    }

    @Test
    fun `IrcTranslationTokenProtector protects and restores code urls and channels`() {
        val raw = "Check `#linux` or &local in https://example.com/path?a=1 and `git status` or ```\nval x = 1\n``` now"
        val protected = IrcTranslationTokenProtector.protect(raw)

        assertThat(protected.tokens).hasSize(5)
        assertThat(protected.maskedText).doesNotContain("https://example.com")
        assertThat(protected.maskedText).doesNotContain("git status")
        assertThat(protected.maskedText).contains("[[T0]]")

        val simulatedTranslation = protected.maskedText
            .replace("Check", "请查看")
            .replace("now", "现在")
        val restored = IrcTranslationTokenProtector.restore(simulatedTranslation, protected.tokens)
        assertThat(restored).contains("`#linux`")
        assertThat(restored).contains("&local")
        assertThat(restored).contains("https://example.com/path?a=1")
        assertThat(restored).contains("`git status`")
        assertThat(restored).contains("```\nval x = 1\n```")
    }

    @Test
    fun `TranslationLanguageCatalog normalizes codes across all seven providers`() {
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("zh-CN", TranslationProvider.GOOGLE),
        ).isEqualTo("zh-CN")
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("zh-TW", TranslationProvider.MICROSOFT_BING),
        ).isEqualTo("zh-Hant")
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("zh-CN", TranslationProvider.MICROSOFT_BING),
        ).isEqualTo("zh-Hans")
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("zh-CN", TranslationProvider.DEEPL),
        ).isEqualTo("ZH-HANS")
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("en-GB", TranslationProvider.DEEPL),
        ).isEqualTo("EN-GB")
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("pt-BR", TranslationProvider.YANDEX),
        ).isEqualTo("pt-BR")
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("ja", TranslationProvider.LINGO_CLOUD),
        ).isEqualTo("ja")
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("zh-CN", TranslationProvider.TRANSMART),
        ).isEqualTo("zh")
        assertThat(
            TranslationLanguageCatalog.normalizeTargetLangForProvider("ja", TranslationProvider.LLM),
        ).contains("日本語")

        assertThrows(IllegalArgumentException::class.java) {
            TranslationLanguageCatalog.normalizeTargetLangForProvider("fi", TranslationProvider.LINGO_CLOUD)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TranslationLanguageCatalog.normalizeTargetLangForProvider("uk", TranslationProvider.TRANSMART)
        }
    }

    @Test
    fun `TranslationLanguageCatalog distinguishes Latin languages and detects foreign channels`() {
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("你好，请问有人在吗？")).isEqualTo("zh")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("こんにちは、元気ですか")).isEqualTo("ja")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("안녕하세요 반갑습니다")).isEqualTo("ko")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("Привет, как дела сегодня?")).isEqualTo("ru")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("Hello, this is a great patch for the client"))
            .isEqualTo("en")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("Bonjour tout le monde, merci pour votre aide"))
            .isEqualTo("fr")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("Hallo und danke für die Hilfe mit dem Server"))
            .isEqualTo("de")

        // Same language as target -> skip
        assertThat(
            TranslationLanguageCatalog.shouldSkipAutoTranslation(
                text = "这是一条中文测试消息",
                targetLang = "zh-CN",
                doNotTranslate = emptySet(),
            ),
        ).isTrue()

        // English excluded -> skip English, but DO NOT skip French!
        assertThat(
            TranslationLanguageCatalog.shouldSkipAutoTranslation(
                text = "Hello, what are you working on today?",
                targetLang = "zh-CN",
                doNotTranslate = setOf("en"),
            ),
        ).isTrue()
        assertThat(
            TranslationLanguageCatalog.shouldSkipAutoTranslation(
                text = "Bonjour tout le monde, merci pour le patch",
                targetLang = "zh-CN",
                doNotTranslate = setOf("en"),
            ),
        ).isFalse()

        // URL/channel-only -> skip
        assertThat(
            TranslationLanguageCatalog.shouldSkipAutoTranslation(
                text = "https://github.com/risin42/NagramX #ircv3",
                targetLang = "zh-CN",
                doNotTranslate = emptySet(),
            ),
        ).isTrue()

        // Foreign channel auto-prompt detection
        assertThat(
            TranslationLanguageCatalog.hasTranslatableForeignMessages(
                messages = listOf(
                    "Hello everyone, this is the new IRCv3 release",
                    "Thanks for testing the client with ZNC today",
                ),
                targetLang = "zh-CN",
                doNotTranslate = emptySet(),
            ),
        ).isTrue()
        assertThat(
            TranslationLanguageCatalog.hasTranslatableForeignMessages(
                messages = listOf("今天天气真不错", "我们晚点测试一下"),
                targetLang = "zh-CN",
                doNotTranslate = emptySet(),
            ),
        ).isFalse()
    }

    @Test
    fun `LlmModelUtil filters non-text models sorts OpenRouter free strips think blocks and injects reasoning`() {
        assertThat(LlmModelUtil.isTextGenerationModel("whisper-1")).isFalse()
        assertThat(LlmModelUtil.isTextGenerationModel("text-embedding-3-large")).isFalse()
        assertThat(LlmModelUtil.isTextGenerationModel("imagen-3.0-generate")).isFalse()
        assertThat(LlmModelUtil.isTextGenerationModel("deepseek-chat")).isTrue()
        assertThat(LlmModelUtil.isTextGenerationModel("google/gemini-2.5-flash:free")).isTrue()

        assertThat(LlmModelUtil.supportsTemperature("gpt-5", LlmPreset.OPENAI)).isFalse()
        assertThat(LlmModelUtil.supportsTemperature("o3-mini", LlmPreset.OPENAI)).isFalse()
        assertThat(LlmModelUtil.supportsTemperature("gemini-2.5-flash", LlmPreset.GOOGLE_VERTEX)).isFalse()
        assertThat(LlmModelUtil.supportsTemperature("deepseek-chat", LlmPreset.DEEPSEEK)).isTrue()

        val sorted = LlmModelUtil.sortModelsForPreset(
            LlmPreset.OPENROUTER,
            listOf("anthropic/claude-3.5-sonnet", "meta/llama-3.3-70b:free", "google/gemma-3:free"),
        )
        assertThat(sorted).containsExactly(
            "google/gemma-3:free",
            "meta/llama-3.3-70b:free",
            "anthropic/claude-3.5-sonnet",
        ).inOrder()

        assertThat(
            LlmModelUtil.stripThinkingAndWrapper("<think>Let me translate carefully...</think>\n<TEXT>你好世界</TEXT>"),
        ).isEqualTo("你好世界")

        val openRouterBody = buildJsonObject {
            LlmModelUtil.applyOpenAiReasoningParameters(
                this,
                LlmPreset.OPENROUTER,
                LlmPreset.OPENROUTER.defaultBaseUrl,
                "openai/gpt-5",
            )
        }
        assertThat(openRouterBody["reasoning"]?.jsonObject?.get("effort")?.jsonPrimitive?.content)
            .isEqualTo("minimal")

        val vercelBody = buildJsonObject {
            LlmModelUtil.applyOpenAiReasoningParameters(
                this,
                LlmPreset.VERCEL_AI_GATEWAY,
                LlmPreset.VERCEL_AI_GATEWAY.defaultBaseUrl,
                "openai/gpt-5",
            )
        }
        assertThat(
            vercelBody["providerOptions"]?.jsonObject?.get("gateway")?.jsonObject?.get("sort")?.jsonPrimitive?.content,
        ).isEqualTo("ttft")
    }

    @Test
    fun `TranslationEngine fixes Chinese newlines and parses multi-shape model responses`() {
        val original = "Line one\nLine two\n\nParagraph two"
        val mangled = "第一行\n\n第二行\n\n第二段"
        assertThat(TranslationEngine.fixChineseNewlines(original, mangled))
            .isEqualTo("第一行\n第二行\n\n第二段")

        val engine = TranslationEngine()
        val geminiModels = engine.parseModelIdsFromResponse(
            """{"data":[{"id":"models/gemini-2.5-flash"},{"id":"models/gemini-2.5-pro"}]}""",
            "https://generativelanguage.googleapis.com/v1beta/openai",
        )
        assertThat(geminiModels).containsExactly("gemini-2.5-flash", "gemini-2.5-pro")

        val altModels = engine.parseModelIdsFromResponse(
            """{"models":[{"id":"qwen2.5:14b"},"llama3.3:70b"]}""",
            "https://ollama.com/v1",
        )
        assertThat(altModels).containsExactly("qwen2.5:14b", "llama3.3:70b")
    }

    @Test
    fun `IrcTextFormatter formatTranslated preserves inline code channels urls and bold`() {
        val spans = IrcTextFormatter.formatTranslated(
            "重连后 **CHATHISTORY** 会保留 `msgid`，详见 #ircv3-spec 和 https://ircv3.net/specs",
            keepMarkdown = true,
        )
        assertThat(spans.any { it is FormattedSpan.InlineCode && it.text == "msgid" }).isTrue()
        assertThat(spans.any { it is FormattedSpan.ChannelLink && it.channelName == "#ircv3-spec" }).isTrue()
        assertThat(spans.any { it is FormattedSpan.Link && it.url == "https://ircv3.net/specs" }).isTrue()
        assertThat(spans.any { it is FormattedSpan.StyledText && it.bold && it.text == "CHATHISTORY" }).isTrue()
    }

    @Test
    fun `TranslationPreferences resolves per-channel target input languages and llm keys`() {
        val prefs = TranslationPreferences(
            targetLanguage = "",
            defaultInputLanguage = "en",
            perChannelTargetLang = mapOf("libera:#linux" to "ja"),
            perChannelInputLang = mapOf("libera:#linux" to "ja"),
            llmPreset = LlmPreset.DEEPSEEK,
            llmApiKeysByPreset = mapOf("DEEPSEEK" to " sk-1 , sk-2, sk-1 ,, sk-3 "),
            llmModelsByPreset = mapOf("DEEPSEEK" to "deepseek-reasoner"),
        )

        assertThat(prefs.effectiveTargetLanguage(Locale.SIMPLIFIED_CHINESE)).isEqualTo("zh-CN")
        assertThat(prefs.targetLanguageForChannel("libera:#linux", Locale.SIMPLIFIED_CHINESE)).isEqualTo("ja")
        assertThat(prefs.targetLanguageForChannel("libera:#arch", Locale.SIMPLIFIED_CHINESE)).isEqualTo("zh-CN")
        assertThat(prefs.inputLanguageForChannel("libera:#linux")).isEqualTo("ja")
        assertThat(prefs.inputLanguageForChannel("libera:#arch")).isEqualTo("en")
        assertThat(prefs.effectiveLlmBaseUrl()).isEqualTo(LlmPreset.DEEPSEEK.defaultBaseUrl)
        assertThat(prefs.effectiveLlmModel()).isEqualTo("deepseek-reasoner")
        assertThat(prefs.llmApiKeyList()).containsExactly("sk-1", "sk-2", "sk-3").inOrder()

        val customPrefs = prefs.copy(
            llmPreset = LlmPreset.CUSTOM,
            llmCustomBaseUrl = "https://my-proxy.internal/v1",
        )
        assertThat(customPrefs.effectiveLlmBaseUrl()).isEqualTo("https://my-proxy.internal/v1")
        assertThat(customPrefs.effectiveLlmModel()).isEqualTo(LlmPreset.CUSTOM.defaultModel)
    }
}
