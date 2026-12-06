package app.astat.irc.core.data.translate

import app.astat.irc.core.model.TranslationProvider
import java.util.Locale

data class LanguageOption(
    val code: String,
    val nativeName: String,
    val englishName: String,
)

object TranslationLanguageCatalog {

    val languages: List<LanguageOption> = listOf(
        LanguageOption("zh-CN", "简体中文", "Chinese (Simplified)"),
        LanguageOption("zh-TW", "繁體中文", "Chinese (Traditional)"),
        LanguageOption("en", "English", "English"),
        LanguageOption("ja", "日本語", "Japanese"),
        LanguageOption("ko", "한국어", "Korean"),
        LanguageOption("ru", "Русский", "Russian"),
        LanguageOption("de", "Deutsch", "German"),
        LanguageOption("fr", "Français", "French"),
        LanguageOption("es", "Español", "Spanish"),
        LanguageOption("pt", "Português", "Portuguese"),
        LanguageOption("pt-BR", "Português (Brasil)", "Portuguese (Brazil)"),
        LanguageOption("it", "Italiano", "Italian"),
        LanguageOption("nl", "Nederlands", "Dutch"),
        LanguageOption("pl", "Polski", "Polish"),
        LanguageOption("tr", "Türkçe", "Turkish"),
        LanguageOption("uk", "Українська", "Ukrainian"),
        LanguageOption("vi", "Tiếng Việt", "Vietnamese"),
        LanguageOption("th", "ไทย", "Thai"),
        LanguageOption("id", "Bahasa Indonesia", "Indonesian"),
        LanguageOption("ar", "العربية", "Arabic"),
        LanguageOption("hi", "हिन्दी", "Hindi"),
        LanguageOption("sv", "Svenska", "Swedish"),
        LanguageOption("cs", "Čeština", "Czech"),
        LanguageOption("fi", "Suomi", "Finnish"),
    )

    private val byLowerCode = languages.associateBy { it.code.lowercase(Locale.ROOT) }

    fun displayNameForCode(code: String): String {
        val clean = code.trim()
        if (clean.isEmpty()) return "System Default"
        val normalized = clean.replace('_', '-').lowercase(Locale.ROOT)
        byLowerCode[normalized]?.let { return "${it.nativeName} (${it.code})" }
        val base = normalized.substringBefore('-')
        byLowerCode[base]?.let { return "${it.nativeName} ($clean)" }
        val locale = codeToLocale(clean)
        return "${locale.getDisplayName(Locale.getDefault())} ($clean)"
    }

    fun shortBadgeCode(code: String): String {
        val norm = code.trim().replace('_', '-').lowercase(Locale.ROOT)
        return when {
            norm.startsWith("zh-tw") || norm.startsWith("zh-hk") || norm.startsWith("zh-hant") -> "繁中"
            norm.startsWith("zh") -> "中"
            else -> norm.substringBefore('-').uppercase(Locale.ROOT).take(3).ifBlank { "EN" }
        }
    }

    fun codeToLocale(code: String): Locale {
        val clean = code.trim()
        if (clean.isEmpty()) return Locale.getDefault()
        val parts = clean.replace('-', '_').split('_')
        val lang = if (parts[0].equals("in", ignoreCase = true)) "id" else parts[0]
        return if (parts.size >= 2 && parts[1].isNotBlank()) {
            Locale(lang, parts[1])
        } else {
            Locale(lang)
        }
    }

    /**
     * Ports NagramX Translator.kt provider language code normalization rules.
     */
    fun normalizeTargetLangForProvider(code: String, provider: TranslationProvider): String {
        val locale = codeToLocale(code)
        var language = locale.language.lowercase(Locale.ROOT)
        if (language == "in") language = "id"
        val country = locale.country.uppercase(Locale.ROOT)
        val normTag = if (country.isNotEmpty()) "$language-$country" else language

        return when (provider) {
            TranslationProvider.GOOGLE -> when {
                language == "zh" && country == "CN" -> "zh-CN"
                language == "zh" && (country == "TW" || country == "HK" || country == "HANT") -> "zh-TW"
                language == "zh" -> "zh-CN"
                else -> language
            }
            TranslationProvider.MICROSOFT_BING -> when {
                language == "zh" && (country == "TW" || country == "HK" || country == "HANT") -> "zh-Hant"
                language == "zh" -> "zh-Hans"
                language == "pt" && country == "PT" -> "pt-PT"
                else -> language
            }
            TranslationProvider.DEEPL -> when {
                language == "en" && (country == "GB" || country == "US") -> "EN-$country"
                language == "pt" && (country == "BR" || country == "PT") -> "PT-$country"
                language == "zh" && (country == "TW" || country == "HK" || country == "HANT") -> "ZH-HANT"
                language == "zh" -> "ZH-HANS"
                else -> language.uppercase(Locale.ROOT)
            }
            TranslationProvider.YANDEX -> when {
                language == "pt" && country == "BR" -> "pt-BR"
                language == "zh" -> "zh"
                else -> language
            }
            TranslationProvider.LINGO_CLOUD -> when (language) {
                "zh", "en", "es", "fr", "ja", "ru" -> language
                else -> throw IllegalArgumentException("LingoCloud does not support target language: $normTag")
            }
            TranslationProvider.TRANSMART -> when (language) {
                "ar", "fr", "fil", "lo", "ja", "it", "hi", "id", "vi",
                "de", "km", "ms", "th", "tr", "zh", "ru", "ko", "pt", "es",
                -> language
                else -> throw IllegalArgumentException("TranSmart does not support target language: $normTag")
            }
            TranslationProvider.LLM -> displayNameForCode(normTag)
        }
    }

    /**
     * Lightweight offline script detection used for auto-translate skip & Do-Not-Translate checks.
     */
    fun detectLikelyLanguage(text: String): String? {
        var han = 0
        var kana = 0
        var hangul = 0
        var cyrillic = 0
        var arabic = 0
        var thai = 0
        var devanagari = 0
        var greek = 0
        var latin = 0

        for (ch in text) {
            when (Character.UnicodeBlock.of(ch)) {
                Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS,
                Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A,
                Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS,
                -> han++
                Character.UnicodeBlock.HIRAGANA,
                Character.UnicodeBlock.KATAKANA,
                -> kana++
                Character.UnicodeBlock.HANGUL_SYLLABLES,
                Character.UnicodeBlock.HANGUL_JAMO,
                -> hangul++
                Character.UnicodeBlock.CYRILLIC -> cyrillic++
                Character.UnicodeBlock.ARABIC -> arabic++
                Character.UnicodeBlock.THAI -> thai++
                Character.UnicodeBlock.DEVANAGARI -> devanagari++
                Character.UnicodeBlock.GREEK -> greek++
                Character.UnicodeBlock.BASIC_LATIN,
                Character.UnicodeBlock.LATIN_1_SUPPLEMENT,
                Character.UnicodeBlock.LATIN_EXTENDED_A,
                Character.UnicodeBlock.LATIN_EXTENDED_B,
                -> if (ch.isLetter()) latin++
                else -> Unit
            }
        }

        val totalLetters = han + kana + hangul + cyrillic + arabic + thai + devanagari + greek + latin
        if (totalLetters == 0) return null

        return when {
            kana > 0 -> "ja"
            hangul >= 2 && hangul >= latin -> "ko"
            han > 0 && han >= latin / 2 -> "zh"
            cyrillic > latin -> "ru"
            arabic > latin -> "ar"
            thai > latin -> "th"
            devanagari > latin -> "hi"
            greek > latin -> "el"
            latin > 0 -> "en"
            else -> null
        }
    }

    fun shouldSkipAutoTranslation(
        text: String,
        targetLang: String,
        doNotTranslate: Set<String>,
    ): Boolean {
        val stripped = IrcTranslationTokenProtector.protect(text).maskedText
            .replace(Regex("""\[\[T\d+]]"""), "")
            .trim()
        if (stripped.length < 2) return true

        val detected = detectLikelyLanguage(stripped) ?: return true
        val targetBase = codeToLocale(targetLang).language.lowercase(Locale.ROOT)
        if (detected == targetBase) return true

        return doNotTranslate.any { excluded ->
            codeToLocale(excluded).language.equals(detected, ignoreCase = true)
        }
    }
}
