package com.aitranslatorpro.main_feature.domain.entity

import androidx.annotation.DrawableRes
import com.aitranslatorpro.R
import java.util.Locale

/**
 * A language the app can translate from/to. [code] is the ML Kit language code.
 * Languages without a drawable ([flagRes] = 0) show the emoji flag of [country].
 */
enum class TranslationLanguage(
    val displayName: String,
    val code: String,
    @DrawableRes val flagRes: Int = 0,
    val country: String? = null
) {
    ENGLISH("English", "en", R.drawable.img_english_flag),
    SPANISH("Spanish", "es", R.drawable.img_spanish_flag),
    FRENCH("French", "fr", R.drawable.img_french_flag),
    ITALIAN("Italian", "it", R.drawable.img_italian_flag),
    JAPANESE("Japanese", "ja", R.drawable.img_japanese_flag),
    ARABIC("Arabic", "ar", R.drawable.img_arabic_flag),
    CHINESE("Chinese", "zh", R.drawable.img_chinese_flag),
    GERMAN("German", "de", R.drawable.img_german_flag),
    PORTUGUESE("Portuguese", "pt", R.drawable.img_portuguese_flag),
    HINDI("Hindi", "hi", R.drawable.img_hindi_flag),
    KOREAN("Korean", "ko", R.drawable.img_korean_flag),
    RUSSIAN("Russian", "ru", R.drawable.img_russian_flag),
    TURKISH("Turkish", "tr", R.drawable.img_turkish_flag),
    DUTCH("Dutch", "nl", R.drawable.img_dutch_flag),
    POLISH("Polish", "pl", R.drawable.img_polish_flag),
    SWEDISH("Swedish", "sv", R.drawable.img_swedish_flag),
    NORWEGIAN("Norwegian", "no", R.drawable.img_norwegian_flag),
    DANISH("Danish", "da", R.drawable.img_danish_flag),
    AFRIKAANS("Afrikaans", "af", country = "ZA"),
    ALBANIAN("Albanian", "sq", country = "AL"),
    BELARUSIAN("Belarusian", "be", country = "BY"),
    BENGALI("Bengali", "bn", country = "BD"),
    BULGARIAN("Bulgarian", "bg", country = "BG"),
    CATALAN("Catalan", "ca", country = "ES"),
    CROATIAN("Croatian", "hr", country = "HR"),
    CZECH("Czech", "cs", country = "CZ"),
    ESPERANTO("Esperanto", "eo"),
    ESTONIAN("Estonian", "et", country = "EE"),
    FINNISH("Finnish", "fi", country = "FI"),
    GALICIAN("Galician", "gl", country = "ES"),
    GEORGIAN("Georgian", "ka", country = "GE"),
    GREEK("Greek", "el", country = "GR"),
    GUJARATI("Gujarati", "gu", country = "IN"),
    HAITIAN_CREOLE("Haitian Creole", "ht", country = "HT"),
    HEBREW("Hebrew", "he", country = "IL"),
    HUNGARIAN("Hungarian", "hu", country = "HU"),
    ICELANDIC("Icelandic", "is", country = "IS"),
    INDONESIAN("Indonesian", "id", country = "ID"),
    IRISH("Irish", "ga", country = "IE"),
    KANNADA("Kannada", "kn", country = "IN"),
    LATVIAN("Latvian", "lv", country = "LV"),
    LITHUANIAN("Lithuanian", "lt", country = "LT"),
    MACEDONIAN("Macedonian", "mk", country = "MK"),
    MALAY("Malay", "ms", country = "MY"),
    MALTESE("Maltese", "mt", country = "MT"),
    MARATHI("Marathi", "mr", country = "IN"),
    PERSIAN("Persian", "fa", country = "IR"),
    ROMANIAN("Romanian", "ro", country = "RO"),
    SLOVAK("Slovak", "sk", country = "SK"),
    SLOVENIAN("Slovenian", "sl", country = "SI"),
    SWAHILI("Swahili", "sw", country = "KE"),
    TAGALOG("Filipino", "tl", country = "PH"),
    TAMIL("Tamil", "ta", country = "IN"),
    TELUGU("Telugu", "te", country = "IN"),
    THAI("Thai", "th", country = "TH"),
    UKRAINIAN("Ukrainian", "uk", country = "UA"),
    URDU("Urdu", "ur", country = "PK"),
    VIETNAMESE("Vietnamese", "vi", country = "VN"),
    WELSH("Welsh", "cy", country = "GB");

    val locale: Locale get() = Locale.forLanguageTag(code)

    /** Name shown on screen, written in the language the app is currently shown in. */
    val localizedName: String
        get() {
            val appLocale = Locale.getDefault()
            return locale.getDisplayLanguage(appLocale).replaceFirstChar { it.titlecase(appLocale) }
        }

    /** The language's own name for itself (e.g. "Español"). */
    val nativeName: String
        get() = locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }

    companion object {
        /** All languages, A to Z in the language the app is shown in. */
        fun sorted(): List<TranslationLanguage> =
            entries.sortedWith(compareBy(java.text.Collator.getInstance()) { it.localizedName })
    }
}
