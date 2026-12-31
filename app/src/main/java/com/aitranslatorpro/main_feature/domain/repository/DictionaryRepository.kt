package com.aitranslatorpro.main_feature.domain.repository

import com.aitranslatorpro.main_feature.domain.entity.DictionaryEntry
import kotlinx.coroutines.flow.Flow

interface DictionaryRepository {
    /** @throws com.aitranslatorpro.main_feature.domain.entity.DictionaryException */
    suspend fun define(word: String): DictionaryEntry

    val recentWords: Flow<List<String>>
    suspend fun addRecent(word: String)
}
