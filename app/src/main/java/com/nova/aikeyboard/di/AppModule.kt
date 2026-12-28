package com.nova.aikeyboard.di

import android.content.Context
import com.nova.aikeyboard.ai.AiService
import com.nova.aikeyboard.data.AiHistoryRepository
import com.nova.aikeyboard.data.DataStoreSettingsRepository
import com.nova.aikeyboard.data.NovaDatabase
import com.nova.aikeyboard.data.SecureApiKeyStore
import com.nova.aikeyboard.data.SettingsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSettingsRepository(@ApplicationContext context: Context): SettingsRepository =
        DataStoreSettingsRepository(context)

    @Provides
    @Singleton
    fun provideSecureApiKeyStore(@ApplicationContext context: Context): SecureApiKeyStore =
        SecureApiKeyStore(context)

    @Provides
    @Singleton
    fun provideAiHistoryRepository(@ApplicationContext context: Context): AiHistoryRepository =
        AiHistoryRepository(NovaDatabase.get(context).aiHistoryDao())

    @Provides
    @Singleton
    fun provideAiService(): AiService = AiService()
}
