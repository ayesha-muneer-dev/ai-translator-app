package com.aitranslatorpro.main_feature.domain.view_model

import com.aitranslatorpro.core.analytics.Analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aitranslatorpro.main_feature.domain.entity.Todo
import com.aitranslatorpro.main_feature.domain.entity.TodoFilter
import com.aitranslatorpro.main_feature.domain.repository.TodoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodoViewModel(private val repository: TodoRepository) : ViewModel() {

    private val _filter = MutableStateFlow(TodoFilter.ALL)
    val filter: StateFlow<TodoFilter> = _filter.asStateFlow()

    val todos: StateFlow<List<Todo>> = combine(repository.observeTodos(), _filter) { list, filter ->
        when (filter) {
            TodoFilter.ALL -> list
            TodoFilter.OPEN -> list.filter { !it.isDone }
            TodoFilter.COMPLETED -> list.filter { it.isDone }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setFilter(filter: TodoFilter) {
        _filter.value = filter
    }

    fun add(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.add(clean)
            Analytics.log("todo_add")
        }
    }

    fun toggle(todo: Todo) {
        viewModelScope.launch {
            repository.setDone(todo.id, !todo.isDone)
            Analytics.log("todo_toggle", "done" to !todo.isDone)
        }
    }

    fun delete(todo: Todo) {
        viewModelScope.launch {
            repository.delete(todo.id)
            Analytics.log("todo_delete")
        }
    }
}
