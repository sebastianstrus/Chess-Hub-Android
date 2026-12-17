package com.sebastianstrus.chesshub.data.language

import java.text.Collator

/** The languages the app is translated into. Right-to-left languages mirror the whole interface. */
enum class AppLanguage(val tag: String, val flag: String, val nativeName: String) {
    /** With the region, because for "en" alone Android would choose another variant than the default texts. */
    ENGLISH("en-US", "🇺🇸", "English"),
    ENGLISH_AUSTRALIA("en-AU", "🇦🇺", "English (Australia)"),
    ENGLISH_CANADA("en-CA", "🇨🇦", "English (Canada)"),
    ENGLISH_UK("en-GB", "🇬🇧", "English (UK)"),
    ARABIC("ar", "🇸🇦", "العربية"),
    BANGLA("bn", "🇧🇩", "বাংলা"),
    CATALAN("ca", "🇦🇩", "Català"),
    CHINESE_SIMPLIFIED("zh-Hans", "🇨🇳", "简体中文"),
    CHINESE_TRADITIONAL("zh-Hant", "🇹🇼", "繁體中文"),
    CROATIAN("hr", "🇭🇷", "Hrvatski"),
    CZECH("cs", "🇨🇿", "Čeština"),
    DANISH("da", "🇩🇰", "Dansk"),
    DUTCH("nl", "🇳🇱", "Nederlands"),
    FINNISH("fi", "🇫🇮", "Suomi"),
    FRENCH("fr", "🇫🇷", "Français"),
    FRENCH_CANADA("fr-CA", "🇨🇦", "Français (Canada)"),
    GERMAN("de", "🇩🇪", "Deutsch"),
    GREEK("el", "🇬🇷", "Ελληνικά"),
    GUJARATI("gu", "🇮🇳", "ગુજરાતી"),
    HEBREW("he", "🇮🇱", "עברית"),
    HINDI("hi", "🇮🇳", "हिन्दी"),
    HUNGARIAN("hu", "🇭🇺", "Magyar"),
    INDONESIAN("id", "🇮🇩", "Bahasa Indonesia"),
    ITALIAN("it", "🇮🇹", "Italiano"),
    JAPANESE("ja", "🇯🇵", "日本語"),
    KANNADA("kn", "🇮🇳", "ಕನ್ನಡ"),
    KOREAN("ko", "🇰🇷", "한국어"),
    MALAY("ms", "🇲🇾", "Bahasa Melayu"),
    MALAYALAM("ml", "🇮🇳", "മലയാളം"),
    MARATHI("mr", "🇮🇳", "मराठी"),
    NORWEGIAN("nb", "🇳🇴", "Norsk"),
    ODIA("or", "🇮🇳", "ଓଡ଼ିଆ"),
    POLISH("pl", "🇵🇱", "Polski"),
    PORTUGUESE_BRAZIL("pt-BR", "🇧🇷", "Português (Brasil)"),
    PORTUGUESE_PORTUGAL("pt-PT", "🇵🇹", "Português (Portugal)"),
    PUNJABI("pa", "🇮🇳", "ਪੰਜਾਬੀ"),
    ROMANIAN("ro", "🇷🇴", "Română"),
    RUSSIAN("ru", "🇷🇺", "Русский"),
    SLOVAK("sk", "🇸🇰", "Slovenčina"),
    SLOVENIAN("sl", "🇸🇮", "Slovenščina"),
    SPANISH("es", "🇪🇸", "Español (España)"),
    SPANISH_MEXICO("es-MX", "🇲🇽", "Español (México)"),
    SWEDISH("sv", "🇸🇪", "Svenska"),
    TAMIL("ta", "🇮🇳", "தமிழ்"),
    TELUGU("te", "🇮🇳", "తెలుగు"),
    THAI("th", "🇹🇭", "ไทย"),
    TURKISH("tr", "🇹🇷", "Türkçe"),
    UKRAINIAN("uk", "🇺🇦", "Українська"),
    URDU("ur", "🇵🇰", "اردو"),
    VIETNAMESE("vi", "🇻🇳", "Tiếng Việt");

    companion object {
        /** Sorted by native name, the way they appear in the language list. */
        val sorted: List<AppLanguage> by lazy {
            val collator = Collator.getInstance()
            entries.sortedWith { a, b -> collator.compare(a.nativeName, b.nativeName) }
        }

        fun fromTag(tag: String): AppLanguage = entries.firstOrNull { it.tag == tag } ?: ENGLISH
    }
}
