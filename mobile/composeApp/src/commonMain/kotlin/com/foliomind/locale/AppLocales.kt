package com.foliomind.locale

/**
 * The proposed 27 launch UI locales (docs 29 §2). Each entry carries a stable BCP-47 tag, the
 * native display name (shown in the selector), an English name (for search fallback), and an
 * RTL flag for layout mirroring.
 *
 * NOTE: this is the interface-language matrix, NOT a claim that all screens are translated or
 * that these are supported document-translation language pairs (docs 29 §2). UI localisation and
 * document-translation coverage are tracked separately.
 */
data class AppLocale(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
)

object AppLocales {
    val all: List<AppLocale> = listOf(
        AppLocale("en", "English", "English"),
        AppLocale("es", "Español", "Spanish"),
        AppLocale("pt", "Português", "Portuguese"),
        AppLocale("fr", "Français", "French"),
        AppLocale("de", "Deutsch", "German"),
        AppLocale("it", "Italiano", "Italian"),
        AppLocale("nl", "Nederlands", "Dutch"),
        AppLocale("pl", "Polski", "Polish"),
        AppLocale("tr", "Türkçe", "Turkish"),
        AppLocale("ru", "Русский", "Russian"),
        AppLocale("uk", "Українська", "Ukrainian"),
        AppLocale("uz", "Oʻzbekcha (Lotin)", "Uzbek (Latin)"),
        AppLocale("uz-Cyrl", "Ўзбекча (Кирилл)", "Uzbek (Cyrillic)"),
        AppLocale("ar", "العربية", "Arabic", isRtl = true),
        AppLocale("fa", "فارسی", "Persian", isRtl = true),
        AppLocale("hi", "हिन्दी", "Hindi"),
        AppLocale("bn", "বাংলা", "Bengali"),
        AppLocale("ur", "اردو", "Urdu", isRtl = true),
        AppLocale("zh-CN", "简体中文", "Chinese (Simplified)"),
        AppLocale("zh-TW", "繁體中文", "Chinese (Traditional)"),
        AppLocale("ja", "日本語", "Japanese"),
        AppLocale("ko", "한국어", "Korean"),
        AppLocale("id", "Bahasa Indonesia", "Indonesian"),
        AppLocale("vi", "Tiếng Việt", "Vietnamese"),
        AppLocale("th", "ไทย", "Thai"),
        AppLocale("ms", "Bahasa Melayu", "Malay"),
        AppLocale("sw", "Kiswahili", "Swahili")
    )

    val default: AppLocale = all.first { it.tag == "en" }

    /** Search by native or English name, case-insensitive (docs 29 §4). */
    fun search(query: String): List<AppLocale> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter {
            it.nativeName.lowercase().contains(q) ||
                it.englishName.lowercase().contains(q) ||
                it.tag.lowercase().contains(q)
        }
    }
}
