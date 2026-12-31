package com.aitranslatorpro.main_feature.domain.repository

import com.aitranslatorpro.main_feature.domain.entity.Note
import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    fun observeNotes(): Flow<List<Note>>
    suspend fun getNote(id: Long): Note?

    /** Inserts a new note (id 0) or updates an existing one. */
    suspend fun save(id: Long, heading: String, body: String)
    suspend fun delete(id: Long)
}
