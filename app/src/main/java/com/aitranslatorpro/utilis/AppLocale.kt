package com.aitranslatorpro.utilis

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.aitranslatorpro.main_feature.domain.entity.AppLanguage

/** The language the app's screens are shown in, plus the "first start" flag. */
object AppLocale {

    private const val PREFS = "app_prefs"
    private const val KEY_LANGUAGE_CHOSEN = "language_chosen"

    /** The language currently applied (falls back to English). */
    fun current(): AppLanguage {
        val tag = AppCompatDelegate.getApplicationLocales().get(0)?.language
            ?: java.util.Locale.getDefault().language
        return AppLanguage.entries.firstOrNull { it.tag.substringBefore('-') == tag
            || (it.tag == "nb" && tag == "no") } ?: AppLanguage.ENGLISH
    }

    /** Applies [language]; the screens are recreated and shown in it. */
    fun apply(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
    }

    fun isLanguageChosen(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LANGUAGE_CHOSEN, false)

    fun markLanguageChosen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_LANGUAGE_CHOSEN, true).apply()
    }
}
