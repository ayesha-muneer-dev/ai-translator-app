package com.aitranslatorpro.main_feature.domain.view_model

import com.aitranslatorpro.core.analytics.Analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.repository.OfflineLanguageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OfflineState(
    val downloaded: Set<TranslationLanguage> = emptySet(),
    val downloading: Set<TranslationLanguage> = emptySet()
)

class OfflineLanguagesViewModel(private val repository: OfflineLanguageRepository) : ViewModel() {

    private val _state = MutableStateFlow(OfflineState())
    val state: StateFlow<OfflineState> = _state.asStateFlow()

    /** Emits once per failed download so the screen can show a message. */
    private val _failures = MutableStateFlow(0)
    val failures: StateFlow<Int> = _failures.asStateFlow()

    init {
        refresh()
    }

    private fun refresh() {
        viewModelScope.launch {
            val downloaded = try { repository.downloaded() } catch (e: Exception) { return@launch }
            _state.update { it.copy(downloaded = downloaded) }
        }
    }

    fun download(language: TranslationLanguage, wifiOnly: Boolean = false) {
        if (language in _state.value.downloading) return
        _state.update { it.copy(downloading = it.downloading + language) }
        viewModelScope.launch {
            try {
                repository.download(language, wifiOnly)
                Analytics.log("offline_language_download", "language" to language.displayName, "result" to "success")
                _state.update { it.copy(downloaded = it.downloaded + language) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Analytics.log("offline_language_download", "language" to language.displayName, "result" to "failed")
                _failures.update { it + 1 }
            } finally {
                _state.update { it.copy(downloading = it.downloading - language) }
            }
        }
    }

    fun delete(language: TranslationLanguage) {
        viewModelScope.launch {
            try {
                repository.delete(language)
                Analytics.log("offline_language_delete", "language" to language.displayName)
                _state.update { it.copy(downloaded = it.downloaded - language) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                refresh()
            }
        }
    }
}
