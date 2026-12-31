package com.aitranslatorpro.main_feature.domain.view_model

import com.aitranslatorpro.core.analytics.Analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.DictionaryError
import com.aitranslatorpro.main_feature.domain.entity.DictionaryException
import com.aitranslatorpro.main_feature.domain.entity.DictionaryState
import com.aitranslatorpro.main_feature.domain.entity.DictionaryTab
import com.aitranslatorpro.main_feature.domain.repository.DictionaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DictionaryViewModel(private val repository: DictionaryRepository) : ViewModel() {

    private val _state = MutableStateFlow<DictionaryState>(DictionaryState.Idle)
    val state: StateFlow<DictionaryState> = _state.asStateFlow()

    private val _tab = MutableStateFlow(DictionaryTab.DEFINITIONS)
    val tab: StateFlow<DictionaryTab> = _tab.asStateFlow()

    val recentWords: StateFlow<List<String>> = repository.recentWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var job: Job? = null

    fun search(input: String) {
        val word = input.trim()
        if (word.isEmpty()) return
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = DictionaryState.Loading
            _tab.value = DictionaryTab.DEFINITIONS
            _state.value = try {
                val entry = repository.define(word)
                repository.addRecent(entry.word.ifBlank { word })
                Analytics.log("dictionary_search", "result" to "found")
                DictionaryState.Result(entry)
            } catch (e: CancellationException) {
                throw e
            } catch (e: DictionaryException) {
                Analytics.log("dictionary_search", "result" to e.error.name)
                DictionaryState.Error(word, e.error)
            } catch (e: Exception) {
                Analytics.log("dictionary_search", "result" to DictionaryError.FAILED.name)
                DictionaryState.Error(word, DictionaryError.FAILED)
            }
        }
    }

    fun selectTab(tab: DictionaryTab) {
        _tab.value = tab
    }

    /** Back to the recent searches list. */
    fun clear() {
        job?.cancel()
        _state.value = DictionaryState.Idle
    }
}
