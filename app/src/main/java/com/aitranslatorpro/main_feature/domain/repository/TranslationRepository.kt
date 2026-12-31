package com.aitranslatorpro.main_feature.domain.repository

import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage

interface TranslationRepository {

    /**
     * Translates [text] on the device. Downloads the language models first when needed and
     * calls [onModelDownloadStarted] before doing so.
     *
     * @throws com.aitranslatorpro.main_feature.domain.entity.TranslationException on failure.
     */
    suspend fun translate(
        text: String,
        from: TranslationLanguage,
        to: TranslationLanguage,
        onModelDownloadStarted: () -> Unit
    ): String
}
