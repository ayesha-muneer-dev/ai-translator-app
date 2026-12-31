package com.aitranslatorpro.main_feature.domain.view_model

import com.aitranslatorpro.core.analytics.Analytics

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.PhraseCategory
import com.aitranslatorpro.main_feature.domain.entity.PhraseItem
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.repository.LanguageSettingsRepository
import com.aitranslatorpro.main_feature.domain.repository.SavedTranslationRepository
import com.aitranslatorpro.main_feature.domain.repository.TranslationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Phrasebook: English phrases of a category, translated on the device to the target language. */
class PhraseListViewModel(
    private val context: Context,
    private val translator: TranslationRepository,
    private val saved: SavedTranslationRepository,
    settings: LanguageSettingsRepository
) : ViewModel() {

    private val _category = MutableStateFlow(PhraseCategory.GREETING)
    val category: StateFlow<PhraseCategory> = _category.asStateFlow()

    private val _query = MutableStateFlow("")

    private val _target = MutableStateFlow(TranslationLanguage.SPANISH)
    val target: StateFlow<TranslationLanguage> = _target.asStateFlow()

    /** Translations already fetched, keyed by target language code and English phrase. */
    private val cache = MutableStateFlow<Map<String, String>>(emptyMap())
    private val failed = MutableStateFlow<Set<String>>(emptySet())

    private val _phrases = MutableStateFlow<List<PhraseItem>>(emptyList())
    val phrases: StateFlow<List<PhraseItem>> = _phrases.asStateFlow()

    /** Phrases already in Saved, as "english|translation", so the bookmark can show as saved. */
    val savedKeys: StateFlow<Map<String, Long>> = saved.observeSaved()
        .map { list -> list.associate { "${it.sourceText}|${it.translatedText}" to it.id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Removes a saved phrase again (the bookmark goes back to white). */
    fun unsave(id: Long) {
        viewModelScope.launch { saved.delete(id) }
    }

    private var job: Job? = null

    init {
        viewModelScope.launch {
            settings.languages.map { (source, target) ->
                // The phrases are English, so translate into the target (or the source if the target is English).
                if (target == TranslationLanguage.ENGLISH) source else target
            }.distinctUntilChanged().collect {
                _target.value = it
                load()
            }
        }
        viewModelScope.launch {
            combine(_category, _query, _target, cache, failed) { category, query, target, done, bad ->
                english(category)
                    .filter { query.isBlank() || it.contains(query.trim(), ignoreCase = true) ||
                        done[key(target, it)]?.contains(query.trim(), ignoreCase = true) == true }
                    .map { PhraseItem(it, done[key(target, it)], key(target, it) in bad) }
            }.collect { _phrases.value = it }
        }
    }

    private fun key(target: TranslationLanguage, phrase: String) = target.code + "|" + phrase

    fun english(category: PhraseCategory): List<String> =
        context.resources.getStringArray(category.phrasesRes).toList()

    fun selectCategory(category: PhraseCategory) {
        _category.value = category
        load()
    }

    fun search(query: String) {
        _query.value = query
    }

    private fun load() {
        job?.cancel()
        val target = _target.value
        val todo = english(_category.value).filter { key(target, it) !in cache.value }
        if (todo.isEmpty()) return
        failed.update { it - todo.map { p -> key(target, p) }.toSet() }
        job = viewModelScope.launch {
            todo.map { phrase ->
                async {
                    try {
                        val text = translator.translate(phrase, TranslationLanguage.ENGLISH, target) {}
                        cache.update { it + (key(target, phrase) to text) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        failed.update { it + key(target, phrase) }
                    }
                }
            }.forEach { it.await() }
        }
    }

    fun retry() = load()

    fun save(item: PhraseItem, onDone: (Boolean) -> Unit) {
        val text = item.translation ?: return
        viewModelScope.launch {
            val wasSaved = saved.save(
                sourceText = item.source,
                translatedText = text,
                sourceLanguage = TranslationLanguage.ENGLISH.displayName,
                targetLanguage = _target.value.displayName,
                kind = SavedKind.TEXT
            )
            if (wasSaved) Analytics.log("phrase_save", "to" to _target.value.displayName)
            onDone(wasSaved)
        }
    }
}
