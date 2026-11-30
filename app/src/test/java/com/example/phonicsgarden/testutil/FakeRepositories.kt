package com.example.phonicsgarden.testutil

import com.example.phonicsgarden.data.local.PhonicsStory
import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.data.local.SeedStories
import com.example.phonicsgarden.data.local.dao.FlashcardDao
import com.example.phonicsgarden.data.local.dao.StoryDao
import com.example.phonicsgarden.data.local.entity.DownloadedFlashcard
import com.example.phonicsgarden.data.local.entity.DownloadedStory
import com.example.phonicsgarden.data.repository.ContentRepository
import com.example.phonicsgarden.data.repository.ContentSyncResult
import com.example.phonicsgarden.data.repository.DownloadedContentCounts
import com.example.phonicsgarden.engine.FlashcardWord
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.data.local.entity.Word
import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.data.repository.AttemptSummary
import com.example.phonicsgarden.data.repository.PlayTimeRepository
import com.example.phonicsgarden.data.repository.ProgressRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.data.repository.WordFamilyRepository
import com.example.phonicsgarden.data.repository.WordFamilyResult
import com.example.phonicsgarden.data.repository.WordPackSyncResult
import com.example.phonicsgarden.data.repository.WordRepository
import com.example.phonicsgarden.data.local.dao.DailyActivityDao
import com.example.phonicsgarden.data.local.entity.DailyActivity
import com.example.phonicsgarden.data.repository.ActivityRepository
import com.example.phonicsgarden.engine.ActivityRecord

import com.example.phonicsgarden.util.SoundEffect
import com.example.phonicsgarden.util.SoundEffects
import com.example.phonicsgarden.util.Speaker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeWordRepository(
    val graphemesList: List<Grapheme> = SeedData.graphemes,
    val wordsList: List<Word> = SeedData.words
) : WordRepository {

    private val graphemesFlow = MutableStateFlow(graphemesList)

    /** What the next [syncWordPack] call returns. */
    var syncResult: WordPackSyncResult = WordPackSyncResult.Success(packVersion = 1, added = 3, rejected = 0)
    val downloadedWordCount = MutableStateFlow(0)

    override fun observeGraphemes(): Flow<List<Grapheme>> = graphemesFlow.asStateFlow()

    override suspend fun allGraphemes(): List<Grapheme> = graphemesList

    override suspend fun wordsStartingWith(letter: String): List<Word> =
        wordsList.filter { it.firstLetter == letter }

    override suspend fun allWords(): List<Word> = wordsList

    override fun observeDownloadedWordCount(): Flow<Int> = downloadedWordCount.asStateFlow()

    override suspend fun seedIfEmpty() {}

    override suspend fun syncWordPack(): WordPackSyncResult = syncResult
}

class FakeProgressRepository : ProgressRepository {
    private val masteryMap = MutableStateFlow<Map<Long, Int>>(emptyMap())
    private val totalAttempts = MutableStateFlow(0)
    private val correctAttempts = MutableStateFlow(0)
    val recordedAttempts = mutableListOf<Triple<Long, String, Boolean>>()

    override fun observeMasteryBoxes(): Flow<Map<Long, Int>> = masteryMap.asStateFlow()

    override suspend fun masteryBoxes(): Map<Long, Int> = masteryMap.value

    override suspend fun recordAttempt(graphemeId: Long, game: String, correct: Boolean) {
        recordedAttempts.add(Triple(graphemeId, game, correct))
        totalAttempts.update { it + 1 }
        if (correct) {
            correctAttempts.update { it + 1 }
            val currentBox = masteryMap.value[graphemeId] ?: 0
            masteryMap.update { it + (graphemeId to (currentBox + 1).coerceAtMost(4)) }
        }
    }

    override fun observeAttemptSummary(): Flow<AttemptSummary> =
        combine(totalAttempts, correctAttempts) { total, correct ->
            AttemptSummary(total, correct)
        }

    fun setMasteryBox(graphemeId: Long, box: Int) {
        masteryMap.update { it + (graphemeId to box) }
    }

    override suspend fun deleteAllProgress() {
        recordedAttempts.clear()
        masteryMap.value = emptyMap()
        totalAttempts.value = 0
        correctAttempts.value = 0
    }
}

class FakeSettingsRepository(
    initialSettings: AppSettings = AppSettings()
) : SettingsRepository {
    private val state = MutableStateFlow(initialSettings)

    override val settings: Flow<AppSettings> = state.asStateFlow()

    override suspend fun setSoundEnabled(enabled: Boolean) {
        state.update { it.copy(soundEnabled = enabled) }
    }

    override suspend fun setReducedMotion(enabled: Boolean) {
        state.update { it.copy(reducedMotion = enabled) }
    }

    override suspend fun setDailyLimitMinutes(minutes: Int) {
        state.update { it.copy(dailyLimitMinutes = minutes) }
    }

    override suspend fun setDarkModeEnabled(enabled: Boolean) {
        state.update { it.copy(darkModeEnabled = enabled) }
    }

    override suspend fun setWordFamiliesEnabled(enabled: Boolean) {
        state.update { it.copy(wordFamiliesEnabled = enabled) }
    }
}

/** Answers every word-family question with [result] and remembers which words were asked about. */
class FakeWordFamilyRepository(
    var result: WordFamilyResult = WordFamilyResult.NoneFound
) : WordFamilyRepository {
    val asked = mutableListOf<String>()

    override suspend fun familyOf(word: String): WordFamilyResult {
        asked += word
        return result
    }
}

class FakePlayTimeRepository : PlayTimeRepository {
    private val played = MutableStateFlow(0L)

    /** Every amount passed to [addPlayTime], in order. */
    val added = mutableListOf<Long>()

    override fun observePlayedTodayMillis(): Flow<Long> = played.asStateFlow()

    override suspend fun addPlayTime(millis: Long) {
        added.add(millis)
        played.update { it + millis }
    }

    override suspend fun resetToday() {
        played.value = 0L
    }

    fun setPlayedMillis(millis: Long) {
        played.value = millis
    }
}

class FakeSoundEffects : SoundEffects {
    val played = mutableListOf<SoundEffect>()

    override fun play(effect: SoundEffect) {
        played.add(effect)
    }
}

class FakeTtsSpeaker : Speaker {
    val spokenTexts = mutableListOf<String>()

    override fun speak(text: String) {
        spokenTexts.add(text)
    }
}

/** Keeps the history in memory. [record] and [recordPlayTime] note what each call added. */
class FakeActivityRepository : ActivityRepository {
    private val rows = MutableStateFlow<List<ActivityRecord>>(emptyList())

    /** What each [record] call added: (game, answers, correct, explored). */
    val recorded = mutableListOf<List<Any>>()
    val playTimes = mutableListOf<Long>()

    override suspend fun record(game: String, answers: Int, correct: Int, explored: Int) {
        recorded.add(listOf(game, answers, correct, explored))
    }

    override suspend fun recordPlayTime(millis: Long) {
        playTimes.add(millis)
    }

    /** Puts a ready-made history in place of whatever was there. */
    fun setRecords(records: List<ActivityRecord>) {
        rows.value = records
    }

    override fun observeLastDays(days: Int): Flow<List<ActivityRecord>> = rows.asStateFlow()

    override suspend fun deleteAll() {
        rows.value = emptyList()
        recorded.clear()
    }
}

/** The history table in memory, so the repository on top of it can be tested without Android. */
class FakeDailyActivityDao : DailyActivityDao {
    val table = MutableStateFlow<List<DailyActivity>>(emptyList())

    override suspend fun insertIfMissing(row: DailyActivity) {
        if (table.value.none { it.day == row.day && it.game == row.game }) table.update { it + row }
    }

    override suspend fun addTo(
        day: String, game: String, answers: Int, correct: Int, explored: Int, playMillis: Long
    ) {
        table.update { rows ->
            rows.map {
                if (it.day == day && it.game == game) {
                    it.copy(
                        answers = it.answers + answers,
                        correct = it.correct + correct,
                        explored = it.explored + explored,
                        playMillis = it.playMillis + playMillis
                    )
                } else it
            }
        }
    }

    override fun observeSince(sinceDay: String): Flow<List<DailyActivity>> =
        table.map { rows -> rows.filter { it.day >= sinceDay }.sortedWith(compareBy({ it.day }, { it.game })) }

    override suspend fun deleteAll() {
        table.value = emptyList()
    }
}

/** Stories and flashcard words held in memory. [syncResult] is what the next [sync] reports (offline unless a test says otherwise). */
class FakeContentRepository(
    stories: List<PhonicsStory> = SeedStories.stories,
    words: List<FlashcardWord> = FlashcardWords.all
) : ContentRepository {
    val storiesFlow = MutableStateFlow(stories)
    val wordsFlow = MutableStateFlow(words)
    val counts = MutableStateFlow(DownloadedContentCounts())
    var syncResult: ContentSyncResult = ContentSyncResult.Failed
    var syncCalls = 0

    override fun observeStories(): Flow<List<PhonicsStory>> = storiesFlow.asStateFlow()
    override fun observeFlashcardWords(): Flow<List<FlashcardWord>> = wordsFlow.asStateFlow()
    override fun observeDownloadedCounts(): Flow<DownloadedContentCounts> = counts.asStateFlow()

    override suspend fun sync(): ContentSyncResult {
        syncCalls++
        return syncResult
    }
}

/** The downloaded-stories table in memory, so the repository on top of it can be tested without Android. */
class FakeStoryDao : StoryDao {
    val table = MutableStateFlow<List<DownloadedStory>>(emptyList())

    override fun observeAll(): Flow<List<DownloadedStory>> = table.map { rows -> rows.sortedBy { it.id } }
    override suspend fun ids(): List<Int> = table.value.map { it.id }
    override suspend fun insertAll(stories: List<DownloadedStory>) {
        table.update { rows -> rows.filter { old -> stories.none { it.id == old.id } } + stories }
    }
    override suspend fun deleteAll() {
        table.value = emptyList()
    }
}

class FakeFlashcardDao : FlashcardDao {
    val table = MutableStateFlow<List<DownloadedFlashcard>>(emptyList())

    override fun observeAll(): Flow<List<DownloadedFlashcard>> = table.map { rows -> rows.sortedBy { it.text } }
    override suspend fun texts(): List<String> = table.value.map { it.text }
    override suspend fun insertAll(words: List<DownloadedFlashcard>) {
        table.update { rows -> rows.filter { old -> words.none { it.text == old.text } } + words }
    }
    override suspend fun deleteAll() {
        table.value = emptyList()
    }
}
