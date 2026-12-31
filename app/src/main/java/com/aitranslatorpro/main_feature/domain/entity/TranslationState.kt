package com.aitranslatorpro.main_feature.domain.entity

/** Why a translation could not be completed. */
enum class TranslationError {
    EMPTY_INPUT,
    NO_INTERNET,
    FAILED
}

/** What the Text Translator screen should currently show. */
sealed interface TranslationState {
    /** Nothing has been translated yet. */
    data object Idle : TranslationState

    /** Translating. [downloadingModel] is true while a language model is being downloaded. */
    data class Loading(val downloadingModel: Boolean) : TranslationState

    data class Success(val text: String) : TranslationState

    data class Error(val error: TranslationError) : TranslationState
}

/** Thrown by the repository when a translation fails. */
class TranslationException(val error: TranslationError, cause: Throwable? = null) :
    Exception(error.name, cause)
