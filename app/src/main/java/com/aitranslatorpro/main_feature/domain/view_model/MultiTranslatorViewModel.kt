package com.aitranslatorpro.main_feature.domain.view_model

import com.aitranslatorpro.core.analytics.Analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.TranslationException
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.repository.LanguageSettingsRepository
import com.aitranslatorpro.main_feature.domain.repository.TranslationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Result of one target language: text, or null while loading / failed ([failed]). */
data class MultiResult(
    val language: TranslationLanguage,
    val text: String? = null,
    val failed: Boolean = false
)

class MultiTranslatorViewModel(
    private val repository: TranslationRepository,
    settings: LanguageSettingsRepository
) : ViewModel() {

    val source: StateFlow<TranslationLanguage> = settings.languages
        .map { it.first }
        .stateIn(viewModelScope, SharingStarted.Eagerly, TranslationLanguage.ENGLISH)

    private val _targets = MutableStateFlow(
        emptyList<TranslationLanguage>()
    )
    val targets: StateFlow<List<TranslationLanguage>> = _targets.asStateFlow()

    private val _results = MutableStateFlow<List<MultiResult>>(emptyList())
    val results: StateFlow<List<MultiResult>> = _results.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private var job: Job? = null

    fun setTargets(languages: List<TranslationLanguage>) {
        _targets.value = languages
    }

    fun addTarget(language: TranslationLanguage) {
        _targets.update { if (language in it) it else it + language }
    }

    fun removeTarget(language: TranslationLanguage) {
        _targets.update { it - language }
    }

    fun clear() {
        job?.cancel()
        _loading.value = false
        _results.value = emptyList()
    }

    fun translate(text: String) {
        val input = text.trim()
        val from = source.value
        val languages = _targets.value.filter { it != from }
        job?.cancel()
        if (input.isEmpty() || languages.isEmpty()) return
        _results.value = languages.map { MultiResult(it) }
        _loading.value = true
        Analytics.log(
            "translate_multi",
            "from" to from.displayName,
            "targets" to languages.size,
            "chars" to input.length
        )
        job = viewModelScope.launch {
            try {
                coroutineScope {
                    languages.map { language ->
                        async {
                            val result = try {
                                MultiResult(language, repository.translate(input, from, language) {})
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: TranslationException) {
                                MultiResult(language, failed = true)
                            } catch (e: Exception) {
                                MultiResult(language, failed = true)
                            }
                            _results.update { list -> list.map { if (it.language == language) result else it } }
                        }
                    }.awaitAll()
                }
            } finally {
                _loading.value = false
            }
        }
    }
}
