package dev.ankanbera.berafall.core.config

data class LanguageOption(
    val tag: String,
    val nativeName: String,
    val englishName: String
)

/**
 * Exactly 50 supported languages with Bengali (বাংলা) first and default.
 */
object SupportedLanguages {
    val all: List<LanguageOption> = listOf(
        LanguageOption("bn-BD", "বাংলা", "Bengali (Default)"),
        LanguageOption("en-US", "English", "English"),
        LanguageOption("hi-IN", "हिन्दी", "Hindi"),
        LanguageOption("as-IN", "অসমীয়া", "Assamese"),
        LanguageOption("ur-PK", "اردو", "Urdu"),
        LanguageOption("ta-IN", "தமிழ்", "Tamil"),
        LanguageOption("te-IN", "తెలుగు", "Telugu"),
        LanguageOption("mr-IN", "मराठी", "Marathi"),
        LanguageOption("gu-IN", "ગુજરાતી", "Gujarati"),
        LanguageOption("kn-IN", "ಕನ್ನಡ", "Kannada"),
        LanguageOption("ml-IN", "മലയാളം", "Malayalam"),
        LanguageOption("pa-IN", "ਪੰਜਾਬੀ", "Punjabi"),
        LanguageOption("or-IN", "ଓଡ଼ିଆ", "Odia"),
        LanguageOption("ne-NP", "नेपाली", "Nepali"),
        LanguageOption("si-LK", "සිංහල", "Sinhala"),
        LanguageOption("ar-SA", "العربية", "Arabic"),
        LanguageOption("fa-IR", "فارسی", "Persian"),
        LanguageOption("zh-CN", "中文 (简体)", "Chinese (Simplified)"),
        LanguageOption("zh-TW", "中文 (繁體)", "Chinese (Traditional)"),
        LanguageOption("ja-JP", "日本語", "Japanese"),
        LanguageOption("ko-KR", "한국어", "Korean"),
        LanguageOption("es-ES", "Español", "Spanish"),
        LanguageOption("fr-FR", "Français", "French"),
        LanguageOption("de-DE", "Deutsch", "German"),
        LanguageOption("pt-BR", "Português", "Portuguese"),
        LanguageOption("ru-RU", "Русский", "Russian"),
        LanguageOption("it-IT", "Italiano", "Italian"),
        LanguageOption("nl-NL", "Nederlands", "Dutch"),
        LanguageOption("pl-PL", "Polski", "Polish"),
        LanguageOption("tr-TR", "Türkçe", "Turkish"),
        LanguageOption("vi-VN", "Tiếng Việt", "Vietnamese"),
        LanguageOption("th-TH", "ไทย", "Thai"),
        LanguageOption("id-ID", "Bahasa Indonesia", "Indonesian"),
        LanguageOption("ms-MY", "Bahasa Melayu", "Malay"),
        LanguageOption("fil-PH", "Filipino", "Filipino"),
        LanguageOption("uk-UA", "Українська", "Ukrainian"),
        LanguageOption("cs-CZ", "Čeština", "Czech"),
        LanguageOption("sv-SE", "Svenska", "Swedish"),
        LanguageOption("da-DK", "Dansk", "Danish"),
        LanguageOption("fi-FI", "Suomi", "Finnish"),
        LanguageOption("nb-NO", "Norsk", "Norwegian"),
        LanguageOption("el-GR", "Ελληνικά", "Greek"),
        LanguageOption("he-IL", "עברית", "Hebrew"),
        LanguageOption("ro-RO", "Română", "Romanian"),
        LanguageOption("hu-HU", "Magyar", "Hungarian"),
        LanguageOption("sk-SK", "Slovenčina", "Slovak"),
        LanguageOption("bg-BG", "Български", "Bulgarian"),
        LanguageOption("hr-HR", "Hrvatski", "Croatian"),
        LanguageOption("sw-KE", "Kiswahili", "Swahili"),
        LanguageOption("af-ZA", "Afrikaans", "Afrikaans")
    )

    val default: LanguageOption get() = all.first()
}
