package com.aitranslatorpro.di

import androidx.room.Room
import com.aitranslatorpro.main_feature.data.repository.DictionaryRepositoryImpl
import com.aitranslatorpro.main_feature.domain.repository.DictionaryRepository
import com.aitranslatorpro.main_feature.domain.view_model.DictionaryViewModel
import com.aitranslatorpro.main_feature.domain.view_model.PhraseListViewModel
import com.aitranslatorpro.main_feature.domain.view_model.MultiTranslatorViewModel
import com.aitranslatorpro.main_feature.domain.view_model.OfflineLanguagesViewModel
import com.aitranslatorpro.main_feature.domain.repository.OfflineLanguageRepository
import com.aitranslatorpro.main_feature.data.repository.OfflineLanguageRepositoryImpl
import com.aitranslatorpro.main_feature.domain.view_model.CameraViewModel
import com.aitranslatorpro.main_feature.domain.repository.TextRecognitionRepository
import com.aitranslatorpro.main_feature.data.repository.TextRecognitionRepositoryImpl
import com.aitranslatorpro.main_feature.domain.view_model.ChooseLanguageViewModel
import com.aitranslatorpro.main_feature.domain.view_model.LanguagePairViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import com.aitranslatorpro.main_feature.data.local.AppDatabase
import com.aitranslatorpro.main_feature.data.local.LanguageSettingsRepositoryImpl
import com.aitranslatorpro.main_feature.data.repository.NoteRepositoryImpl
import com.aitranslatorpro.main_feature.data.repository.SavedTranslationRepositoryImpl
import com.aitranslatorpro.main_feature.data.repository.TodoRepositoryImpl
import com.aitranslatorpro.main_feature.data.repository.TranslationRepositoryImpl
import com.aitranslatorpro.main_feature.domain.repository.LanguageSettingsRepository
import com.aitranslatorpro.main_feature.domain.repository.NoteRepository
import com.aitranslatorpro.main_feature.domain.repository.SavedTranslationRepository
import com.aitranslatorpro.main_feature.domain.repository.TodoRepository
import com.aitranslatorpro.main_feature.domain.repository.TranslationRepository
import com.aitranslatorpro.main_feature.domain.view_model.NoteEditorViewModel
import com.aitranslatorpro.main_feature.domain.view_model.NotesViewModel
import com.aitranslatorpro.main_feature.domain.view_model.SavedTranslationViewModel
import com.aitranslatorpro.main_feature.domain.view_model.TextTranslatorViewModel
import com.aitranslatorpro.main_feature.domain.view_model.TodoViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    // Remote Config feature flags
    single { com.aitranslatorpro.core.config.RemoteConfigManager() }

    // Database
    single {
        Room.databaseBuilder(androidContext(), AppDatabase::class.java, "ai_translator.db").build()
    }
    single { get<AppDatabase>().todoDao() }
    single { get<AppDatabase>().noteDao() }
    single { get<AppDatabase>().savedTranslationDao() }

    // Repositories
    single<TranslationRepository> { TranslationRepositoryImpl() }
    single<TodoRepository> { TodoRepositoryImpl(get()) }
    single<NoteRepository> { NoteRepositoryImpl(get()) }
    single<SavedTranslationRepository> { SavedTranslationRepositoryImpl(get()) }
    single<LanguageSettingsRepository> { LanguageSettingsRepositoryImpl(androidContext()) }
    single<OfflineLanguageRepository> { OfflineLanguageRepositoryImpl() }
    single<TextRecognitionRepository> { TextRecognitionRepositoryImpl() }
    single { HttpClient(Android) { install(HttpTimeout) { requestTimeoutMillis = 15_000 } } }
    single<DictionaryRepository> { DictionaryRepositoryImpl(androidContext(), get()) }

    // ViewModels
    viewModel { TextTranslatorViewModel(get(), get(), get()) }
    viewModel { TodoViewModel(get()) }
    viewModel { PhraseListViewModel(androidContext(), get(), get(), get()) }
    viewModel { MultiTranslatorViewModel(get(), get()) }
    viewModel { OfflineLanguagesViewModel(get()) }
    viewModel { CameraViewModel(get()) }
    viewModel { (forSource: Boolean) -> ChooseLanguageViewModel(get(), forSource) }
    viewModel { LanguagePairViewModel(get()) }
    viewModel { DictionaryViewModel(get()) }
    viewModel { NotesViewModel(get()) }
    viewModel { SavedTranslationViewModel(get()) }
    viewModel { (noteId: Long) -> NoteEditorViewModel(get(), noteId) }
}
