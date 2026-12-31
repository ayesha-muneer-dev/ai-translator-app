package com.aitranslatorpro.main_feature.domain.entity

data class Todo(
    val id: Long,
    val title: String,
    val isDone: Boolean,
    val tag: String?,
    val createdAt: Long
)

enum class TodoFilter { ALL, OPEN, COMPLETED }
