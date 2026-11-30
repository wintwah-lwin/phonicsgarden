package com.example.phonicsgarden.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Datamuse word-finding API (https://www.datamuse.com/api/). It needs no account or key and
 * is asked only for a spelling pattern such as `*at`; nothing about the child is sent.
 */
interface DatamuseApi {

    /**
     * Words matching a spelling [pattern] (`*` is any run of letters, `?` is one letter). With
     * [metadata] `f` each word also carries a tag `f:<times per million words>` saying how common it is.
     */
    @GET("words")
    suspend fun words(
        @Query("sp") pattern: String,
        @Query("md") metadata: String = "f",
        @Query("max") max: Int = DEFAULT_MAX
    ): List<DatamuseWordDto>

    companion object {
        const val BASE_URL = "https://api.datamuse.com/"
        const val DEFAULT_MAX = 100
    }
}

@Serializable
data class DatamuseWordDto(
    val word: String = "",
    val score: Int? = null,
    val tags: List<String> = emptyList()
)
