package com.aitranslatorpro.main_feature.domain.entity

data class Note(
    val id: Long,
    val heading: String,
    val body: String,
    val updatedAt: Long
)
