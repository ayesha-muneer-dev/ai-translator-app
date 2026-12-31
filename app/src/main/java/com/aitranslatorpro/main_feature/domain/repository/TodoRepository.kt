package com.aitranslatorpro.main_feature.domain.repository

import com.aitranslatorpro.main_feature.domain.entity.Todo
import kotlinx.coroutines.flow.Flow

interface TodoRepository {
    fun observeTodos(): Flow<List<Todo>>
    suspend fun add(title: String)
    suspend fun setDone(id: Long, done: Boolean)
    suspend fun delete(id: Long)
}
