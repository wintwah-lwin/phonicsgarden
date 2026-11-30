package com.example.phonicsgarden.di

import com.example.phonicsgarden.data.repository.ActivityRepository
import com.example.phonicsgarden.data.repository.ActivityRepositoryImpl
import com.example.phonicsgarden.data.repository.ContentRepository
import com.example.phonicsgarden.data.repository.ContentRepositoryImpl
import com.example.phonicsgarden.data.repository.PlayTimeRepository
import com.example.phonicsgarden.data.repository.PlayTimeRepositoryImpl
import com.example.phonicsgarden.data.repository.ProgressRepository
import com.example.phonicsgarden.data.repository.ProgressRepositoryImpl
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.data.repository.SettingsRepositoryImpl
import com.example.phonicsgarden.data.repository.WordFamilyRepository
import com.example.phonicsgarden.data.repository.WordFamilyRepositoryImpl
import com.example.phonicsgarden.data.repository.WordRepository
import com.example.phonicsgarden.data.repository.WordRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds repository interfaces to implementations so ViewModels can be tested with fakes. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton
    abstract fun bindWordRepository(impl: WordRepositoryImpl): WordRepository

    @Binds @Singleton
    abstract fun bindProgressRepository(impl: ProgressRepositoryImpl): ProgressRepository

    @Binds @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds @Singleton
    abstract fun bindContentRepository(impl: ContentRepositoryImpl): ContentRepository

    @Binds @Singleton
    abstract fun bindActivityRepository(impl: ActivityRepositoryImpl): ActivityRepository

    @Binds @Singleton
    abstract fun bindPlayTimeRepository(impl: PlayTimeRepositoryImpl): PlayTimeRepository

    @Binds @Singleton
    abstract fun bindWordFamilyRepository(impl: WordFamilyRepositoryImpl): WordFamilyRepository
}
