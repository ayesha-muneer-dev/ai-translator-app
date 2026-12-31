package com.aitranslatorpro.main_feature.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aitranslatorpro.main_feature.domain.entity.DictionaryEntry
import com.aitranslatorpro.main_feature.domain.entity.DictionaryError
import com.aitranslatorpro.main_feature.domain.entity.DictionaryException
import com.aitranslatorpro.main_feature.domain.repository.DictionaryRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodeURLPathPart
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dictionaryDataStore by preferencesDataStore(name = "dictionary")

/** Looks words up in the free dictionaryapi.dev service with Ktor. */
class DictionaryRepositoryImpl(
    private val context: Context,
    private val client: HttpClient
) : DictionaryRepository {

    override suspend fun define(word: String): DictionaryEntry {
        try {
            val response = client.get("$BASE_URL${word.encodeURLPathPart()}")
            if (response.status == HttpStatusCode.NotFound) {
                throw DictionaryException(DictionaryError.NOT_FOUND)
            }
            if (response.status != HttpStatusCode.OK) {
                throw DictionaryException(DictionaryError.FAILED)
            }
            return parse(response.bodyAsText())
        } catch (e: CancellationException) {
            throw e
        } catch (e: DictionaryException) {
            throw e
        } catch (e: IOException) {
            throw DictionaryException(DictionaryError.NO_INTERNET, e)
        } catch (e: Exception) {
            throw DictionaryException(DictionaryError.FAILED, e)
        }
    }

    private fun parse(json: String): DictionaryEntry {
        val first = JSONArray(json).optJSONObject(0)
            ?: throw DictionaryException(DictionaryError.NOT_FOUND)
        val meanings = mutableListOf<DictionaryEntry.Meaning>()
        val meaningArray = first.optJSONArray("meanings") ?: JSONArray()
        for (i in 0 until meaningArray.length()) {
            val meaning = meaningArray.getJSONObject(i)
            val definitions = mutableListOf<DictionaryEntry.Definition>()
            val synonyms = linkedSetOf<String>().apply { addAll(meaning.strings("synonyms")) }
            val antonyms = linkedSetOf<String>().apply { addAll(meaning.strings("antonyms")) }
            val defArray = meaning.optJSONArray("definitions") ?: JSONArray()
            for (j in 0 until defArray.length()) {
                val def = defArray.getJSONObject(j)
                definitions += DictionaryEntry.Definition(
                    text = def.optString("definition"),
                    example = def.optString("example").takeIf { it.isNotBlank() }
                )
                synonyms.addAll(def.strings("synonyms"))
                antonyms.addAll(def.strings("antonyms"))
            }
            meanings += DictionaryEntry.Meaning(
                partOfSpeech = meaning.optString("partOfSpeech"),
                definitions = definitions,
                synonyms = synonyms.toList(),
                antonyms = antonyms.toList()
            )
        }
        return DictionaryEntry(
            word = first.optString("word"),
            phonetic = first.optString("phonetic").ifBlank { firstPhonetic(first) },
            meanings = meanings
        )
    }

    private fun firstPhonetic(entry: JSONObject): String {
        val phonetics = entry.optJSONArray("phonetics") ?: return ""
        for (i in 0 until phonetics.length()) {
            val text = phonetics.getJSONObject(i).optString("text")
            if (text.isNotBlank()) return text
        }
        return ""
    }

    private fun JSONObject.strings(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).map { array.getString(it) }
    }

    override val recentWords: Flow<List<String>> =
        context.dictionaryDataStore.data.map { prefs ->
            prefs[RECENT]?.split(SEPARATOR)?.filter { it.isNotBlank() } ?: emptyList()
        }

    override suspend fun addRecent(word: String) {
        context.dictionaryDataStore.edit { prefs ->
            val current = prefs[RECENT]?.split(SEPARATOR)?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(word) + current.filterNot { it.equals(word, ignoreCase = true) })
                .take(MAX_RECENT)
            prefs[RECENT] = updated.joinToString(SEPARATOR)
        }
    }

    private companion object {
        const val BASE_URL = "https://api.dictionaryapi.dev/api/v2/entries/en/"
        const val SEPARATOR = "\n"
        const val MAX_RECENT = 8
        val RECENT = stringPreferencesKey("recent_words")
    }
}
