package com.aitranslatorpro.main_feature.data.repository

import com.aitranslatorpro.main_feature.domain.entity.TranslationError
import com.aitranslatorpro.main_feature.domain.entity.TranslationException
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.repository.TranslationRepository
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.MlKitException
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

/** On-device translation using ML Kit. */
class TranslationRepositoryImpl : TranslationRepository {

    private val translators = ConcurrentHashMap<String, Translator>()
    private val modelManager = RemoteModelManager.getInstance()

    override suspend fun translate(
        text: String,
        from: TranslationLanguage,
        to: TranslationLanguage,
        onModelDownloadStarted: () -> Unit
    ): String {
        if (from == to) return text
        return try {
            val translator = translatorFor(from, to)
            if (!isModelDownloaded(from) || !isModelDownloaded(to)) {
                onModelDownloadStarted()
            }
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            translator.translate(text).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw TranslationException(e.toTranslationError(), e)
        }
    }

    private fun translatorFor(from: TranslationLanguage, to: TranslationLanguage): Translator =
        translators.getOrPut("${from.code}-${to.code}") {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(from.code)
                    .setTargetLanguage(to.code)
                    .build()
            )
        }

    private suspend fun isModelDownloaded(language: TranslationLanguage): Boolean =
        modelManager.isModelDownloaded(TranslateRemoteModel.Builder(language.code).build()).await()

    private fun Exception.toTranslationError(): TranslationError {
        val noNetwork = this is IOException ||
            (this is MlKitException && errorCode == MlKitException.NETWORK_ISSUE)
        return if (noNetwork) TranslationError.NO_INTERNET else TranslationError.FAILED
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { continuation.resume(it) }
        addOnFailureListener { continuation.resumeWithException(it) }
        addOnCanceledListener { continuation.cancel() }
    }
}
