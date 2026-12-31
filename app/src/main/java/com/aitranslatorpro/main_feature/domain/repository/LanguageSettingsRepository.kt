package com.aitranslatorpro.main_feature.domain.repository

import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import kotlinx.coroutines.flow.Flow

interface LanguageSettingsRepository {
    /** The user's chosen (source, target) languages. */
    val languages: Flow<Pair<TranslationLanguage, TranslationLanguage>>
    suspend fun setLanguages(source: TranslationLanguage, target: TranslationLanguage)

    /** Picks [language] for one side; if it equals the other side, the two sides swap. */
    suspend fun choose(language: TranslationLanguage, forSource: Boolean)
}
