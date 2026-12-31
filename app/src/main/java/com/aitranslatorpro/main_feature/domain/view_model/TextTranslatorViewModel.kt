package com.aitranslatorpro.main_feature.domain.view_model

import com.aitranslatorpro.core.analytics.Analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.TranslationError
import com.aitranslatorpro.main_feature.domain.entity.TranslationException
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.entity.TranslationState
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.domain.repository.LanguageSettingsRepository
import com.aitranslatorpro.main_feature.domain.repository.SavedTranslationRepository
import com.aitranslatorpro.main_feature.domain.repository.TranslationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TextTranslatorViewModel(
    private val repository: TranslationRepository,
    private val savedRepository: SavedTranslationRepository,
    private val settings: LanguageSettingsRepository
) : ViewModel() {

    private val _state = MutableStateFlow<TranslationState>(TranslationState.Idle)
    val state: StateFlow<TranslationState> = _state.asStateFlow()

    private val _sourceLanguage = MutableStateFlow(TranslationLanguage.ENGLISH)
    val sourceLanguage: StateFlow<TranslationLanguage> = _sourceLanguage.asStateFlow()

    private val _targetLanguage = MutableStateFlow(TranslationLanguage.SPANISH)
    val targetLanguage: StateFlow<TranslationLanguage> = _targetLanguage.asStateFlow()

    private var translateJob: Job? = null

    init {
        // Follow the languages chosen in settings (and on the Choose Language screen).
        viewModelScope.launch {
            settings.languages.collect { (source, target) ->
                _sourceLanguage.value = source
                _targetLanguage.value = target
            }
        }
    }

    fun translate(text: String) {
        val input = text.trim()
        if (input.isEmpty()) {
            _state.value = TranslationState.Error(TranslationError.EMPTY_INPUT)
            return
        }
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            _state.value = TranslationState.Loading(downloadingModel = false)
            _state.value = try {
                val result = repository.translate(
                    text = input,
                    from = _sourceLanguage.value,
                    to = _targetLanguage.value,
                    onModelDownloadStarted = {
                        _state.value = TranslationState.Loading(downloadingModel = true)
                    }
                )
                Analytics.log(
                    "translate_text",
                    "from" to _sourceLanguage.value.displayName,
                    "to" to _targetLanguage.value.displayName,
                    "chars" to input.length
                )
                TranslationState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: TranslationException) {
                Analytics.log("translate_failed", "reason" to e.error.name)
                TranslationState.Error(e.error)
            } catch (e: Exception) {
                Analytics.log("translate_failed", "reason" to TranslationError.FAILED.name)
                TranslationState.Error(TranslationError.FAILED)
            }
        }
    }

    /** Swaps the two languages and clears the previous result. */
    fun swapLanguages() {
        translateJob?.cancel()
        val source = _sourceLanguage.value
        _sourceLanguage.value = _targetLanguage.value
        _targetLanguage.value = source
        _state.value = TranslationState.Idle
        viewModelScope.launch {
            settings.setLanguages(_sourceLanguage.value, _targetLanguage.value)
        }
    }

    /**
     * Saves the current translation. [onDone] gets true when saved, false when it was already
     * saved, and null when there is no translation to save.
     */
    fun saveCurrent(sourceText: String, kind: SavedKind, onDone: (Boolean?) -> Unit) {
        val result = (_state.value as? TranslationState.Success)?.text
        val input = sourceText.trim()
        if (result == null || input.isEmpty()) {
            onDone(null)
            return
        }
        viewModelScope.launch {
            val saved = savedRepository.save(
                sourceText = input,
                translatedText = result,
                sourceLanguage = _sourceLanguage.value.displayName,
                targetLanguage = _targetLanguage.value.displayName,
                kind = kind
            )
            if (saved) Analytics.log("save_translation", "kind" to kind.name)
            onDone(saved)
        }
    }
}
