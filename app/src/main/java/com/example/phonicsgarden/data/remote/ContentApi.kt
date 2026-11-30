package com.example.phonicsgarden.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET

/**
 * Extra stories and flashcard words, as plain JSON files in this project's GitHub repository
 * (`content/stories.json`, `content/flashcards.json`). They are public, curated by us, and fetching
 * them sends nothing about the child. Everything downloaded is validated before it is stored.
 */
interface ContentApi {
    @GET("$REPO_PATH/content/stories.json")
    suspend fun stories(): StoryPackDto

    @GET("$REPO_PATH/content/flashcards.json")
    suspend fun flashcards(): FlashcardPackDto

    companion object {
        const val REPO_PATH = "wintwah-lwin/phonicsgarden/main"
    }
}

@Serializable
data class StoryPackDto(
    val version: Int = 0,
    val stories: List<StoryDto> = emptyList()
)

@Serializable
data class StoryDto(
    val id: Int = 0,
    val title: String = "",
    val phase: Int = 0,
    val emoji: String = "",
    val description: String = "",
    val sentences: List<String> = emptyList(),
    val pictures: List<String> = emptyList()
)

@Serializable
data class FlashcardPackDto(
    val version: Int = 0,
    val words: List<FlashcardDto> = emptyList()
)

/** [units] are the sound tiles of the word separated by spaces, for example "sh i p". */
@Serializable
data class FlashcardDto(
    val text: String = "",
    val units: String = "",
    val emoji: String = ""
)
