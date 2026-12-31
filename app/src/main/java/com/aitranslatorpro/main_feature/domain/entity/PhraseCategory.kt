package com.aitranslatorpro.main_feature.domain.entity

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import com.aitranslatorpro.R

enum class PhraseCategory(@StringRes val titleRes: Int, @ArrayRes val phrasesRes: Int) {
    GREETING(R.string.category_greeting, R.array.phrases_greeting),
    LANGUAGE(R.string.category_language, R.array.phrases_language),
    MONEY(R.string.category_money, R.array.phrases_money),
    GENERAL(R.string.category_general, R.array.phrases_general),
    BASICS(R.string.category_basics, R.array.phrases_basics)
}

/** [translation] is null while loading and when it [failed]. */
data class PhraseItem(
    val source: String,
    val translation: String? = null,
    val failed: Boolean = false
)
