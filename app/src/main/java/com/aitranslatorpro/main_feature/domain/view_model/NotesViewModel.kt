package com.aitranslatorpro.main_feature.domain.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.Note
import com.aitranslatorpro.main_feature.domain.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotesViewModel(private val repository: NoteRepository) : ViewModel() {

    private val query = MutableStateFlow("")

    /** True when the list is empty because the search matched nothing. */
    val notes: StateFlow<NotesUiState> = combine(repository.observeNotes(), query) { all, q ->
        val text = q.trim()
        val shown = if (text.isEmpty()) all else all.filter {
            it.heading.contains(text, ignoreCase = true) || it.body.contains(text, ignoreCase = true)
        }
        NotesUiState(shown, searching = text.isNotEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    fun search(text: String) {
        query.value = text
    }

    fun delete(note: Note) {
        viewModelScope.launch { repository.delete(note.id) }
    }
}

data class NotesUiState(val notes: List<Note> = emptyList(), val searching: Boolean = false)
