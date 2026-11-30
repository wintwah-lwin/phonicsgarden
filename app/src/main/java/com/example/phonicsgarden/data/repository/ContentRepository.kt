package com.example.phonicsgarden.data.repository

import com.example.phonicsgarden.data.local.PhonicsStory
import com.example.phonicsgarden.data.local.SeedStories
import com.example.phonicsgarden.data.local.dao.FlashcardDao
import com.example.phonicsgarden.data.local.dao.StoryDao
import com.example.phonicsgarden.data.local.entity.DownloadedFlashcard
import com.example.phonicsgarden.data.local.entity.DownloadedStory
import com.example.phonicsgarden.data.remote.ContentApi
import com.example.phonicsgarden.engine.ContentValidator
import com.example.phonicsgarden.engine.FlashcardEntry
import com.example.phonicsgarden.engine.FlashcardWord
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.engine.StoryEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** How much extra content has been downloaded and is kept on the device. */
data class DownloadedContentCounts(val stories: Int = 0, val flashcards: Int = 0)

/** Outcome of checking the online stories and flashcards. */
sealed interface ContentSyncResult {
    /** [storiesAdded] and [flashcardsAdded] are new ones; [rejected] entries failed validation and were ignored. */
    data class Success(val storiesAdded: Int, val flashcardsAdded: Int, val rejected: Int) : ContentSyncResult
    /** Neither file could be fetched (offline, unavailable or unreadable). What is stored still works. */
    data object Failed : ContentSyncResult
}

/**
 * Stories and flashcard words: the ones built into the app plus any downloaded from the online
 * content packs and kept in Room. Screens read from here, so they work the same offline.
 */
interface ContentRepository {
    /** Built-in stories followed by downloaded ones, grouped by phase. */
    fun observeStories(): Flow<List<PhonicsStory>>

    /** Built-in flashcard words plus downloaded ones. */
    fun observeFlashcardWords(): Flow<List<FlashcardWord>>

    fun observeDownloadedCounts(): Flow<DownloadedContentCounts>

    /** Fetches, validates and stores both content packs. Never throws for network problems. */
    suspend fun sync(): ContentSyncResult
}

@Singleton
class ContentRepositoryImpl @Inject constructor(
    private val api: ContentApi,
    private val storyDao: StoryDao,
    private val flashcardDao: FlashcardDao
) : ContentRepository {

    override fun observeStories(): Flow<List<PhonicsStory>> = storyDao.observeAll().map { downloaded ->
        // sortedBy is stable, so inside a phase the built-in stories stay first.
        (SeedStories.stories + downloaded.map { it.toStory() }).sortedBy { it.phase }
    }

    override fun observeFlashcardWords(): Flow<List<FlashcardWord>> = flashcardDao.observeAll().map { downloaded ->
        FlashcardWords.all + downloaded.map { it.toWord() }
    }

    override fun observeDownloadedCounts(): Flow<DownloadedContentCounts> =
        combine(storyDao.observeAll(), flashcardDao.observeAll()) { stories, cards ->
            DownloadedContentCounts(stories.size, cards.size)
        }

    override suspend fun sync(): ContentSyncResult {
        // Each pack is fetched on its own, so one that is missing does not stop the other.
        val stories = syncStories()
        val flashcards = syncFlashcards()
        if (stories == null && flashcards == null) return ContentSyncResult.Failed
        return ContentSyncResult.Success(
            storiesAdded = stories?.added ?: 0,
            flashcardsAdded = flashcards?.added ?: 0,
            rejected = (stories?.rejected ?: 0) + (flashcards?.rejected ?: 0)
        )
    }

    private class PartResult(val added: Int, val rejected: Int)

    /** Null when the pack could not be fetched or read. */
    private suspend fun syncStories(): PartResult? = try {
        val pack = api.stories()
        val validation = ContentValidator.validateStories(
            pack.stories.map { StoryEntry(it.id, it.title, it.phase, it.emoji, it.description, it.sentences, it.pictures) }
        )
        val before = storyDao.ids().toSet()
        // A pack with nothing usable in it never wipes what is already stored.
        if (validation.accepted.isNotEmpty()) {
            storyDao.replaceAll(validation.accepted.map { it.toRow() })
        }
        PartResult(validation.accepted.count { it.id !in before }, validation.rejected)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private suspend fun syncFlashcards(): PartResult? = try {
        val pack = api.flashcards()
        val validation = ContentValidator.validateFlashcards(
            entries = pack.words.map { FlashcardEntry(it.text, it.units.trim().split(Regex("\\s+")), it.emoji) },
            alreadyHave = FlashcardWords.all.map { it.text }.toSet()
        )
        val before = flashcardDao.texts().toSet()
        if (validation.accepted.isNotEmpty()) {
            flashcardDao.replaceAll(validation.accepted.map { DownloadedFlashcard(it.text, it.tiles.joinToString(" "), it.emoji) })
        }
        PartResult(validation.accepted.count { it.text !in before }, validation.rejected)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}

private fun StoryEntry.toRow() = DownloadedStory(
    id = id,
    title = title,
    phase = phase,
    emoji = emoji,
    description = description,
    sentences = sentences.joinToString("\n"),
    pictures = pictures.joinToString("\n")
)

private fun DownloadedStory.toStory() = PhonicsStory(
    id = id,
    title = title,
    phase = phase,
    emoji = emoji,
    description = description,
    sentences = sentences.split("\n"),
    pictures = if (pictures.isEmpty()) emptyList() else pictures.split("\n")
)

private fun DownloadedFlashcard.toWord() = FlashcardWords.create(
    text = text,
    tiles = units.split(" "),
    emoji = emoji.ifEmpty { null }
)
