package com.example.phonicsgarden.data.repository

import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.data.local.WordPictures
import com.example.phonicsgarden.data.local.dao.GraphemeDao
import com.example.phonicsgarden.data.local.dao.WordDao
import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.data.local.entity.Word
import com.example.phonicsgarden.data.remote.WordPackApi
import com.example.phonicsgarden.engine.PackEntry
import com.example.phonicsgarden.engine.WordPackValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of checking the online word pack. */
sealed interface WordPackSyncResult {
    /** [added] words were new; [rejected] entries failed validation and were ignored. */
    data class Success(val packVersion: Int, val added: Int, val rejected: Int) : WordPackSyncResult
    data object Failed : WordPackSyncResult
}

interface WordRepository {
    fun observeGraphemes(): Flow<List<Grapheme>>
    /** Every letter sound. Nothing is locked; the sound picker lets a grown-up narrow it down. */
    suspend fun allGraphemes(): List<Grapheme>
    suspend fun wordsStartingWith(letter: String): List<Word>

    /** Every word (all of which have pictures). */
    suspend fun allWords(): List<Word>

    /** How many extra words have been downloaded from the online word pack. */
    fun observeDownloadedWordCount(): Flow<Int>

    suspend fun seedIfEmpty()

    /** Downloads, validates and stores the online word pack. Never throws for network problems. */
    suspend fun syncWordPack(): WordPackSyncResult
}

@Singleton
class WordRepositoryImpl @Inject constructor(
    private val graphemeDao: GraphemeDao,
    private val wordDao: WordDao,
    private val api: WordPackApi
) : WordRepository {

    override fun observeGraphemes(): Flow<List<Grapheme>> = graphemeDao.observeAll()

    override suspend fun allGraphemes(): List<Grapheme> = graphemeDao.getAll()

    override suspend fun wordsStartingWith(letter: String): List<Word> =
        wordDao.byFirstLetter(letter)

    override suspend fun allWords(): List<Word> = wordDao.getAll()

    override fun observeDownloadedWordCount(): Flow<Int> =
        wordDao.observeCountBySource(Word.SOURCE_PACK)

    override suspend fun seedIfEmpty() {
        // Adds any sound that is not stored yet, so an older install (18 letters) gains the rest.
        val stored = graphemeDao.getAll().map { it.id }.toSet()
        val missing = SeedData.graphemes.filter { it.id !in stored }
        if (missing.isNotEmpty()) graphemeDao.insertAll(missing)
        // Words are inserted with IGNORE on conflict, so this is cheap and adds new bundled words.
        wordDao.insertAll(SeedData.words)
        // Older installs stored "chair" under "c" and "ice" under short "i": file them under the right sound.
        val phaseBySound = SeedData.graphemes.associate { it.letter to it.phase }
        WordPictures.leadingSoundOverrides.forEach { (text, sound) ->
            wordDao.updateLeadingSound(text, sound, phaseBySound[sound] ?: 1)
        }
    }

    override suspend fun syncWordPack(): WordPackSyncResult = try {
        val pack = api.wordPack()
        val taughtLetters = graphemeDao.getAll().associate { it.letter to it.phase }

        // Never trust downloaded content: validate every entry before it is stored.
        val validation = WordPackValidator.validate(
            entries = pack.words.map { PackEntry(it.text, it.emoji) },
            taughtLetters = taughtLetters
        )
        val rowIds = wordDao.insertAll(
            validation.accepted.map {
                val sound = WordPictures.leadingSound(it.text)
                Word(
                    text = it.text,
                    firstLetter = sound,
                    phase = taughtLetters[sound] ?: it.phase,
                    emoji = it.emoji,
                    source = Word.SOURCE_PACK
                )
            }
        )
        WordPackSyncResult.Success(
            packVersion = pack.version,
            added = rowIds.count { it != -1L },
            rejected = validation.rejected
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        WordPackSyncResult.Failed // offline or the file is unavailable: bundled words still work
    }
}
