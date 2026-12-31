package com.aitranslatorpro.main_feature.domain.entity

enum class SavedKind { TEXT, VOICE, CAMERA }

data class SavedTranslation(
    val id: Long,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val kind: SavedKind,
    val createdAt: Long
)
