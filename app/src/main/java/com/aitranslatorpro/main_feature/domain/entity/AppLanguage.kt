package com.aitranslatorpro.main_feature.domain.entity

import androidx.annotation.DrawableRes
import com.aitranslatorpro.R

/** A language the app's own screens can be shown in. */
enum class AppLanguage(
    val nativeName: String,
    val englishName: String,
    val tag: String,
    @DrawableRes val flagRes: Int
) {
    ENGLISH("English", "English", "en", R.drawable.img_english_flag),
    SPANISH("Español", "Spanish", "es", R.drawable.img_spanish_flag),
    FRENCH("Français", "French", "fr", R.drawable.img_french_flag),
    GERMAN("Deutsch", "German", "de", R.drawable.img_german_flag),
    PORTUGUESE("Português", "Portuguese", "pt", R.drawable.img_portuguese_flag),
    ITALIAN("Italiano", "Italian", "it", R.drawable.img_italian_flag),
    JAPANESE("日本語", "Japanese", "ja", R.drawable.img_japanese_flag),
    KOREAN("한국어", "Korean", "ko", R.drawable.img_korean_flag),
    CHINESE("中文", "Chinese", "zh", R.drawable.img_chinese_flag),
    ARABIC("العربية", "Arabic", "ar", R.drawable.img_arabic_flag),
    HINDI("हिन्दी", "Hindi", "hi", R.drawable.img_hindi_flag),
    RUSSIAN("Русский", "Russian", "ru", R.drawable.img_russian_flag),
    TURKISH("Türkçe", "Turkish", "tr", R.drawable.img_turkish_flag),
    DUTCH("Nederlands", "Dutch", "nl", R.drawable.img_dutch_flag),
    POLISH("Polski", "Polish", "pl", R.drawable.img_polish_flag),
    SWEDISH("Svenska", "Swedish", "sv", R.drawable.img_swedish_flag),
    NORWEGIAN("Norsk", "Norwegian", "nb", R.drawable.img_norwegian_flag),
    DANISH("Dansk", "Danish", "da", R.drawable.img_danish_flag)
}
