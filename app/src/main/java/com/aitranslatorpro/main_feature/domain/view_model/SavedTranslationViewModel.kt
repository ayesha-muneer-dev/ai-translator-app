package com.aitranslatorpro.main_feature.domain.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.domain.entity.SavedTranslation
import com.aitranslatorpro.main_feature.domain.repository.SavedTranslationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SavedTranslationViewModel(
    private val repository: SavedTranslationRepository
) : ViewModel() {

    /** null means "All". */
    private val _kind = MutableStateFlow<SavedKind?>(null)
    val kind: StateFlow<SavedKind?> = _kind.asStateFlow()

    val items: StateFlow<List<SavedTranslation>> =
        combine(repository.observeSaved(), _kind) { list, kind ->
            if (kind == null) list else list.filter { it.kind == kind }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setKind(kind: SavedKind?) {
        _kind.value = kind
    }

    fun delete(item: SavedTranslation) {
        viewModelScope.launch { repository.delete(item.id) }
    }
}
