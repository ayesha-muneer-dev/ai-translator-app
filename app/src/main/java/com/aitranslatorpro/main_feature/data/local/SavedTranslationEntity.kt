package com.aitranslatorpro.main_feature.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.domain.entity.SavedTranslation
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_translations")
data class SavedTranslationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val kind: String,
    val createdAt: Long
) {
    fun toDomain() = SavedTranslation(
        id = id,
        sourceText = sourceText,
        translatedText = translatedText,
        sourceLanguage = sourceLanguage,
        targetLanguage = targetLanguage,
        kind = SavedKind.entries.firstOrNull { it.name == kind } ?: SavedKind.TEXT,
        createdAt = createdAt
    )
}

@Dao
interface SavedTranslationDao {
    @Query("SELECT * FROM saved_translations ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedTranslationEntity>>

    @Query(
        "SELECT COUNT(*) FROM saved_translations WHERE sourceText = :source AND " +
            "translatedText = :translated AND sourceLanguage = :from AND targetLanguage = :to"
    )
    suspend fun countSame(source: String, translated: String, from: String, to: String): Int

    @Insert
    suspend fun insert(item: SavedTranslationEntity)

    @Query("DELETE FROM saved_translations WHERE id = :id")
    suspend fun delete(id: Long)
}
