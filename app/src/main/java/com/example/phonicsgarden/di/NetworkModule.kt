package com.example.phonicsgarden.di

import android.content.Context
import com.example.phonicsgarden.data.remote.ContentApi
import com.example.phonicsgarden.data.remote.DatamuseApi
import com.example.phonicsgarden.data.remote.WordPackApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true }

    /**
     * Short timeouts so a poor connection never leaves the app waiting, and a small disk cache so
     * the content files are only downloaded again when they have changed (GitHub sends an ETag,
     * and OkHttp revalidates with it).
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(@ApplicationContext context: Context): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .cache(Cache(File(context.cacheDir, "content-http"), 2L * 1024 * 1024))
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(json: Json, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(WordPackApi.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideWordPackApi(retrofit: Retrofit): WordPackApi =
        retrofit.create(WordPackApi::class.java)

    @Provides
    @Singleton
    fun provideContentApi(retrofit: Retrofit): ContentApi =
        retrofit.create(ContentApi::class.java)

    /** Datamuse lives at its own address, so it gets its own Retrofit (same client and JSON settings). */
    @Provides
    @Singleton
    @Named("datamuse")
    fun provideDatamuseRetrofit(json: Json, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(DatamuseApi.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideDatamuseApi(@Named("datamuse") retrofit: Retrofit): DatamuseApi =
        retrofit.create(DatamuseApi::class.java)
}
