package com.example.phonicsgarden.data.repository

import com.example.phonicsgarden.data.remote.DatamuseApi
import com.example.phonicsgarden.engine.DictionaryWord
import com.example.phonicsgarden.engine.WordFamily
import kotlinx.coroutines.CancellationException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** What came back when asking for a card's word family. */
sealed interface WordFamilyResult {
    data class Found(val words: List<String>) : WordFamilyResult

    /** The service answered, but nothing in the answer was suitable for a child. */
    data object NoneFound : WordFamilyResult

    /** Offline, timed out or the service failed. The card still works without it. */
    data object Unavailable : WordFamilyResult
}

interface WordFamilyRepository {
    suspend fun familyOf(word: String): WordFamilyResult
}

/**
 * Asks Datamuse for words that end like [familyOf]'s word, then keeps only what [WordFamily] accepts.
 * Answers are remembered while the app runs, so flipping back to a card does not ask again. Only the
 * card's own word is ever sent; nothing about the child.
 */
@Singleton
class WordFamilyRepositoryImpl @Inject constructor(
    private val api: DatamuseApi
) : WordFamilyRepository {

    private val cache = ConcurrentHashMap<String, List<String>>()

    override suspend fun familyOf(word: String): WordFamilyResult {
        val key = word.lowercase()
        cache[key]?.let { return resultOf(it) }
        val rime = WordFamily.rime(key) ?: return WordFamilyResult.NoneFound
        return try {
            val raw = api.words(pattern = WordFamily.pattern(rime))
            val chosen = WordFamily.choose(key, rime, raw.map { DictionaryWord(it.word, frequencyOf(it.tags)) })
            cache[key] = chosen
            resultOf(chosen)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            WordFamilyResult.Unavailable // never crash a flashcard because a word service is down
        }
    }

    private fun resultOf(words: List<String>): WordFamilyResult =
        if (words.isEmpty()) WordFamilyResult.NoneFound else WordFamilyResult.Found(words)

    /** The tag "f:12.5" means 12.5 times per million words. */
    private fun frequencyOf(tags: List<String>): Double? =
        tags.firstOrNull { it.startsWith("f:") }?.removePrefix("f:")?.toDoubleOrNull()
}
