package com.aitranslatorpro.main_feature.domain.repository

import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage

interface OfflineLanguageRepository {
    suspend fun downloaded(): Set<TranslationLanguage>
    /** @throws Exception when the download fails (for example, no internet). */
    suspend fun download(language: TranslationLanguage, wifiOnly: Boolean = false)
    suspend fun delete(language: TranslationLanguage)
}
