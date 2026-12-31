package com.aitranslatorpro.main_feature.domain.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.repository.LanguageSettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Picks the source ([forSource] = true) or target language. */
class ChooseLanguageViewModel(
    private val settings: LanguageSettingsRepository,
    private val forSource: Boolean
) : ViewModel() {

    val languages: List<TranslationLanguage> = TranslationLanguage.sorted()

    val selected: StateFlow<TranslationLanguage?> = settings.languages
        .map { (source, target) -> if (forSource) source else target }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun pick(language: TranslationLanguage, onDone: () -> Unit) {
        viewModelScope.launch {
            settings.choose(language, forSource)
            onDone()
        }
    }
}

/** Shows and swaps the chosen language pair (used by Home and Camera). */
class LanguagePairViewModel(private val settings: LanguageSettingsRepository) : ViewModel() {

    val languages: StateFlow<Pair<TranslationLanguage, TranslationLanguage>> = settings.languages
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            TranslationLanguage.ENGLISH to TranslationLanguage.SPANISH
        )

    fun swap() {
        val (source, target) = languages.value
        viewModelScope.launch { settings.setLanguages(target, source) }
    }
}
