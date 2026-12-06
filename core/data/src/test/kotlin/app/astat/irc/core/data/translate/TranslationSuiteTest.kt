package app.astat.irc.core.data.translate

import app.astat.irc.core.model.LlmPreset
import app.astat.irc.core.model.TranslationPreferences
import app.astat.irc.core.model.TranslationProvider
import com.google.common.truth.Truth.assertThat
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
    fun `TranslationLanguageCatalog detects scripts and skips matching or excluded languages`() {
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("你好，请问有人在吗？")).isEqualTo("zh")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("こんにちは、元気ですか")).isEqualTo("ja")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("안녕하세요 반갑습니다")).isEqualTo("ko")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("Привет, как дела сегодня?")).isEqualTo("ru")
        assertThat(TranslationLanguageCatalog.detectLikelyLanguage("Hello world from IRCv3")).isEqualTo("en")

        assertThat(
            TranslationLanguageCatalog.shouldSkipAutoTranslation(
                text = "这是一条中文测试消息",
                targetLang = "zh-CN",
                doNotTranslate = emptySet(),
            ),
        ).isTrue()

        assertThat(
            TranslationLanguageCatalog.shouldSkipAutoTranslation(
                text = "Bonjour tout le monde",
                targetLang = "zh-CN",
                doNotTranslate = setOf("en"),
            ),
        ).isTrue()

        assertThat(
            TranslationLanguageCatalog.shouldSkipAutoTranslation(
                text = "https://github.com/risin42/NagramX #ircv3",
                targetLang = "zh-CN",
                doNotTranslate = emptySet(),
            ),
        ).isTrue()

        assertThat(
            TranslationLanguageCatalog.shouldSkipAutoTranslation(
                text = "Patch merged cleanly into main",
                targetLang = "zh-CN",
                doNotTranslate = emptySet(),
            ),
        ).isFalse()
    }

    @Test
    fun `TranslationPreferences resolves defaults per channel and rotates llm keys`() {
        val prefs = TranslationPreferences(
            targetLanguage = "",
            defaultInputLanguage = "en",
            perChannelInputLang = mapOf("libera:#linux" to "ja"),
            llmPreset = LlmPreset.DEEPSEEK,
            llmApiKeysByPreset = mapOf("DEEPSEEK" to " sk-1 , sk-2, sk-1 ,, sk-3 "),
            llmModelsByPreset = mapOf("DEEPSEEK" to "deepseek-reasoner"),
        )

        assertThat(prefs.effectiveTargetLanguage(Locale.SIMPLIFIED_CHINESE)).isEqualTo("zh-CN")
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
