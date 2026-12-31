package com.aitranslatorpro.main_feature.data.repository

import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.repository.OfflineLanguageRepository
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Manages the ML Kit translation models stored on the device. */
class OfflineLanguageRepositoryImpl : OfflineLanguageRepository {

    private val manager = RemoteModelManager.getInstance()

    private fun model(language: TranslationLanguage) =
        TranslateRemoteModel.Builder(language.code).build()

    override suspend fun downloaded(): Set<TranslationLanguage> {
        val codes = manager.getDownloadedModels(TranslateRemoteModel::class.java).await()
            .map { it.language }.toSet()
        return TranslationLanguage.entries.filter { it.code in codes }.toSet()
    }

    override suspend fun download(language: TranslationLanguage, wifiOnly: Boolean) {
        val conditions = DownloadConditions.Builder().apply { if (wifiOnly) requireWifi() }.build()
        manager.download(model(language), conditions).await()
    }

    override suspend fun delete(language: TranslationLanguage) {
        manager.deleteDownloadedModel(model(language)).await()
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
    }
}
