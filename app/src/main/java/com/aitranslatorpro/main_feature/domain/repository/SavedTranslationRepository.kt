package com.aitranslatorpro.main_feature.domain.repository

import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.domain.entity.SavedTranslation
import kotlinx.coroutines.flow.Flow

interface SavedTranslationRepository {
    fun observeSaved(): Flow<List<SavedTranslation>>

    /** @return false when the same translation was already saved. */
    suspend fun save(
        sourceText: String,
        translatedText: String,
        sourceLanguage: String,
        targetLanguage: String,
        kind: SavedKind
    ): Boolean

    suspend fun delete(id: Long)
}
