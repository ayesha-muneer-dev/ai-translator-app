package com.aitranslatorpro.main_feature.domain.entity

data class DictionaryEntry(
    val word: String,
    val phonetic: String,
    val meanings: List<Meaning>
) {
    data class Meaning(
        val partOfSpeech: String,
        val definitions: List<Definition>,
        val synonyms: List<String>,
        val antonyms: List<String>
    )

    data class Definition(val text: String, val example: String?)
}

enum class DictionaryError { NOT_FOUND, NO_INTERNET, FAILED }

class DictionaryException(val error: DictionaryError, cause: Throwable? = null) :
    Exception(error.name, cause)

enum class DictionaryTab { DEFINITIONS, SYNONYMS, ANTONYMS }

sealed interface DictionaryState {
    /** Nothing searched yet: show the recent searches. */
    data object Idle : DictionaryState
    data object Loading : DictionaryState
    data class Result(val entry: DictionaryEntry) : DictionaryState
    data class Error(val word: String, val error: DictionaryError) : DictionaryState
}
