package com.aitranslatorpro.main_feature.data.repository

import com.aitranslatorpro.main_feature.data.local.NoteDao
import com.aitranslatorpro.main_feature.data.local.NoteEntity
import com.aitranslatorpro.main_feature.data.local.SavedTranslationDao
import com.aitranslatorpro.main_feature.data.local.SavedTranslationEntity
import com.aitranslatorpro.main_feature.data.local.TodoDao
import com.aitranslatorpro.main_feature.data.local.TodoEntity
import com.aitranslatorpro.main_feature.domain.entity.Note
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.domain.entity.SavedTranslation
import com.aitranslatorpro.main_feature.domain.entity.Todo
import com.aitranslatorpro.main_feature.domain.repository.NoteRepository
import com.aitranslatorpro.main_feature.domain.repository.SavedTranslationRepository
import com.aitranslatorpro.main_feature.domain.repository.TodoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TodoRepositoryImpl(private val dao: TodoDao) : TodoRepository {
    override fun observeTodos(): Flow<List<Todo>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun add(title: String) =
        dao.insert(TodoEntity(title = title, createdAt = System.currentTimeMillis()))

    override suspend fun setDone(id: Long, done: Boolean) = dao.setDone(id, done)
    override suspend fun delete(id: Long) = dao.delete(id)
}

class NoteRepositoryImpl(private val dao: NoteDao) : NoteRepository {
    override fun observeNotes(): Flow<List<Note>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getNote(id: Long): Note? = dao.getById(id)?.toDomain()

    override suspend fun save(id: Long, heading: String, body: String) =
        dao.upsert(NoteEntity(id, heading, body, System.currentTimeMillis()))

    override suspend fun delete(id: Long) = dao.delete(id)
}

class SavedTranslationRepositoryImpl(
    private val dao: SavedTranslationDao
) : SavedTranslationRepository {

    override fun observeSaved(): Flow<List<SavedTranslation>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun save(
        sourceText: String,
        translatedText: String,
        sourceLanguage: String,
        targetLanguage: String,
        kind: SavedKind
    ): Boolean {
        if (dao.countSame(sourceText, translatedText, sourceLanguage, targetLanguage) > 0) {
            return false
        }
        dao.insert(
            SavedTranslationEntity(
                sourceText = sourceText,
                translatedText = translatedText,
                sourceLanguage = sourceLanguage,
                targetLanguage = targetLanguage,
                kind = kind.name,
                createdAt = System.currentTimeMillis()
            )
        )
        return true
    }

    override suspend fun delete(id: Long) = dao.delete(id)
}
