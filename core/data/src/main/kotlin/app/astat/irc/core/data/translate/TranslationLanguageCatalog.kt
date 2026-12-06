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

    private val latinStopwords: Map<String, Set<String>> = mapOf(
        "en" to setOf(
            "the", "and", "is", "are", "was", "were", "have", "has", "that", "this",
            "with", "for", "not", "you", "your", "from", "they", "what", "when", "will",
            "can", "about", "just", "there", "their", "would", "could", "should", "hello", "thanks",
        ),
        "fr" to setOf(
            "le", "la", "les", "des", "une", "est", "sont", "avec", "pour", "dans",
            "pas", "vous", "nous", "mais", "bonjour", "merci", "tout", "comme", "cette", "qui",
        ),
        "de" to setOf(
            "der", "die", "das", "und", "ist", "sind", "nicht", "ich", "sie", "wir",
            "mit", "auf", "für", "ein", "eine", "auch", "aber", "hallo", "danke", "wie",
        ),
        "es" to setOf(
            "el", "la", "los", "las", "que", "por", "para", "con", "una", "como",
            "pero", "más", "hola", "gracias", "todo", "está", "son", "muy", "también", "este",
        ),
        "pt" to setOf(
            "que", "não", "para", "com", "uma", "por", "mais", "como", "mas", "olá",
            "obrigado", "você", "isso", "está", "também", "muito", "pelo", "pela", "dos", "das",
        ),
        "it" to setOf(
            "che", "non", "per", "una", "con", "sono", "come", "ciao", "grazie", "anche",
            "questo", "questa", "tutto", "della", "delle", "degli", "molto", "bene", "dove",
        ),
        "nl" to setOf(
            "het", "een", "van", "dat", "niet", "voor", "met", "zijn", "maar", "ook",
            "naar", "deze", "hallo", "bedankt", "hebben", "wordt", "nog", "wel",
        ),
        "pl" to setOf(
            "nie", "jest", "się", "tak", "jak", "ale", "tylko", "bardzo", "cześć", "dzięki",
            "może", "przez", "tego", "który", "wszystko", "gdzie", "kiedy",
        ),
        "tr" to setOf(
            "bir", "ve", "bu", "için", "ile", "ama", "çok", "daha", "merhaba", "teşekkürler",
            "olan", "gibi", "nasıl", "evet", "hayır", "ben", "sen",
        ),
        "vi" to setOf(
            "không", "của", "và", "là", "có", "cho", "trong", "được", "một", "này",
            "người", "với", "những", "chào", "cảm", "bạn", "tôi",
        ),
        "id" to setOf(
            "yang", "dan", "ini", "itu", "untuk", "dengan", "tidak", "dari", "pada", "juga",
            "bisa", "ada", "akan", "sudah", "saya", "kamu", "terima", "kasih",
        ),
    )

    private val latinWordRegex = Regex("""[\p{L}']+""")

    /**
     * Lightweight offline script + Latin-language stopword/diacritic detector used for
     * auto-translate skip, Do-Not-Translate checks, and foreign-channel banner detection.
     * Avoids falsely classifying non-English Latin languages (fr/de/es/pt/etc.) as English.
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
                Character.UnicodeBlock.LATIN_EXTENDED_ADDITIONAL,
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
            latin > 0 -> detectLatinLanguage(text)
            else -> null
        }
    }

    private fun detectLatinLanguage(text: String): String? {
        val lower = text.lowercase(Locale.ROOT)
        // Strong unique script diacritics first
        if (lower.any { it in "ăâđêôơưạảấầẩẫậắằẳẵặẹẻẽếềểễệỉịọỏốồổỗộớờởỡợụủứừửữựỳỷỹỵ" }) return "vi"
        if (lower.any { it in "ğışİ" }) return "tr"
        if (lower.any { it in "ąćęłńśźż" }) return "pl"
        if (lower.contains('ß')) return "de"
        if (lower.any { it in "¿¡ñ" }) return "es"
        if (lower.any { it in "ãõ" }) return "pt"

        val words = latinWordRegex.findAll(lower).map { it.value }.toList()
        if (words.isEmpty()) return null

        var bestLang: String? = null
        var bestScore = 0
        var secondScore = 0
        for ((lang, stops) in latinStopwords) {
            var score = 0
            for (w in words) {
                if (w in stops) score++
            }
            if (score > bestScore) {
                secondScore = bestScore
                bestScore = score
                bestLang = lang
            } else if (score > secondScore) {
                secondScore = score
            }
        }
        return when {
            bestScore >= 2 && bestScore > secondScore -> bestLang
            bestScore == 1 && words.size <= 4 && secondScore == 0 -> bestLang
            // Ambiguous Latin text (e.g. short technical jargon or unknown European language):
            // return null instead of blindly assuming English so auto-translate does not skip it.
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
        if (stripped.none { it.isLetter() }) return true

        val detected = detectLikelyLanguage(stripped) ?: return false
        val targetBase = codeToLocale(targetLang).language.lowercase(Locale.ROOT)
        if (detected == targetBase) return true

        return doNotTranslate.any { excluded ->
            codeToLocale(excluded).language.equals(detected, ignoreCase = true)
        }
    }

    fun hasTranslatableForeignMessages(
        messages: List<String>,
        targetLang: String,
        doNotTranslate: Set<String>,
        minCount: Int = 2,
    ): Boolean {
        var foreignHits = 0
        for (msg in messages) {
            val stripped = IrcTranslationTokenProtector.protect(msg).maskedText
                .replace(Regex("""\[\[T\d+]]"""), "")
                .trim()
            if (stripped.length < 4 || stripped.none { it.isLetter() }) continue
            val detected = detectLikelyLanguage(stripped) ?: continue
            val targetBase = codeToLocale(targetLang).language.lowercase(Locale.ROOT)
            if (detected == targetBase) continue
            val isIgnored = doNotTranslate.any { excluded ->
                codeToLocale(excluded).language.equals(detected, ignoreCase = true)
            }
            if (!isIgnored) {
                foreignHits++
                if (foreignHits >= minCount) return true
            }
        }
        return false
    }
}
