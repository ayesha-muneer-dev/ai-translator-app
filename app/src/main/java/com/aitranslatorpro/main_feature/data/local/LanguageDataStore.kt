package com.aitranslatorpro.main_feature.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.repository.LanguageSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** Keeps the chosen translation languages in DataStore. */
class LanguageSettingsRepositoryImpl(private val context: Context) : LanguageSettingsRepository {

    override val languages: Flow<Pair<TranslationLanguage, TranslationLanguage>> =
        context.settingsDataStore.data.map { prefs: Preferences ->
            languageOf(prefs[SOURCE], TranslationLanguage.ENGLISH) to
                languageOf(prefs[TARGET], TranslationLanguage.SPANISH)
        }

    override suspend fun setLanguages(source: TranslationLanguage, target: TranslationLanguage) {
        context.settingsDataStore.edit {
            it[SOURCE] = source.code
            it[TARGET] = target.code
        }
    }

    override suspend fun choose(language: TranslationLanguage, forSource: Boolean) {
        val (source, target) = languages.first()
        val (newSource, newTarget) = if (forSource) {
            if (language == target) language to source else language to target
        } else {
            if (language == source) target to language else source to language
        }
        setLanguages(newSource, newTarget)
    }

    private fun languageOf(code: String?, default: TranslationLanguage) =
        TranslationLanguage.entries.firstOrNull { it.code == code } ?: default

    private companion object {
        val SOURCE = stringPreferencesKey("source_language")
        val TARGET = stringPreferencesKey("target_language")
    }
}
