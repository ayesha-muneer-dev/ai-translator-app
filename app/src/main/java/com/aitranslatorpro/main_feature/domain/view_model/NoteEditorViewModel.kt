package com.aitranslatorpro.main_feature.domain.view_model

import com.aitranslatorpro.core.analytics.Analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.Note
import com.aitranslatorpro.main_feature.domain.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Edits one note; [noteId] is 0 for a new note. */
class NoteEditorViewModel(
    private val repository: NoteRepository,
    private val noteId: Long
) : ViewModel() {

    private val _note = MutableStateFlow<Note?>(null)
    val note: StateFlow<Note?> = _note.asStateFlow()

    init {
        if (noteId != 0L) {
            viewModelScope.launch { _note.value = repository.getNote(noteId) }
        }
    }

    /** Saves the note, then calls [onSaved]. Does nothing when both fields are blank. */
    fun save(heading: String, body: String, onSaved: (Boolean) -> Unit) {
        if (heading.isBlank() && body.isBlank()) {
            onSaved(false)
            return
        }
        viewModelScope.launch {
            repository.save(noteId, heading.trim(), body.trim())
            Analytics.log("note_save", "is_new" to (noteId == 0L))
            onSaved(true)
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (noteId == 0L) {
            onDeleted()
            return
        }
        viewModelScope.launch {
            repository.delete(noteId)
            Analytics.log("note_delete")
            onDeleted()
        }
    }
}
