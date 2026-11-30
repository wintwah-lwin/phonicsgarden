package com.example.phonicsgarden.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.phonicsgarden.data.local.entity.Attempt
import com.example.phonicsgarden.data.local.entity.DailyActivity
import com.example.phonicsgarden.data.local.entity.DownloadedFlashcard
import com.example.phonicsgarden.data.local.entity.DownloadedStory
import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.data.local.entity.Mastery
import com.example.phonicsgarden.data.local.entity.Word
import kotlinx.coroutines.flow.Flow

@Dao
interface GraphemeDao {
    @Query("SELECT * FROM graphemes ORDER BY id")
    fun observeAll(): Flow<List<Grapheme>>

    @Query("SELECT * FROM graphemes ORDER BY id")
    suspend fun getAll(): List<Grapheme>

    @Query("SELECT COUNT(*) FROM graphemes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<Grapheme>)
}

@Dao
interface WordDao {
    @Query("SELECT * FROM words WHERE firstLetter = :letter")
    suspend fun byFirstLetter(letter: String): List<Word>

    @Query("SELECT * FROM words")
    suspend fun getAll(): List<Word>

    /** Corrects the starting sound of a word that is already stored (e.g. "chair" is "ch", not "c"). */
    @Query("UPDATE words SET firstLetter = :sound, phase = :phase WHERE text = :text")
    suspend fun updateLeadingSound(text: String, sound: String, phase: Int)

    @Query("SELECT COUNT(*) FROM words WHERE source = :source")
    fun observeCountBySource(source: String): Flow<Int>

    /** Words that already exist are ignored. Returns the new row id, or -1 for an ignored word. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<Word>): List<Long>
}

@Dao
interface AttemptDao {
    @Insert
    suspend fun insert(attempt: Attempt)

    @Query("SELECT COUNT(*) FROM attempts")
    fun observeTotal(): Flow<Int>

    @Query("SELECT COUNT(*) FROM attempts WHERE correct = 1")
    fun observeCorrect(): Flow<Int>

    @Query("DELETE FROM attempts")
    suspend fun deleteAll()
}

@Dao
interface MasteryDao {
    @Query("SELECT * FROM mastery")
    fun observeAll(): Flow<List<Mastery>>

    @Query("SELECT * FROM mastery")
    suspend fun getAll(): List<Mastery>

    @Query("SELECT * FROM mastery WHERE graphemeId = :id")
    suspend fun get(id: Long): Mastery?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mastery: Mastery)

    @Query("DELETE FROM mastery")
    suspend fun deleteAll()
}

@Dao
interface DailyActivityDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(row: DailyActivity)

    @Query(
        """
        UPDATE daily_activity
        SET answers = answers + :answers,
            correct = correct + :correct,
            explored = explored + :explored,
            playMillis = playMillis + :playMillis
        WHERE day = :day AND game = :game
        """
    )
    suspend fun addTo(day: String, game: String, answers: Int, correct: Int, explored: Int, playMillis: Long)

    /**
     * Adds to one day's row for one game, creating it first if needed. Insert-then-update rather
     * than an SQL upsert, because older Android versions ship an SQLite without ON CONFLICT DO UPDATE.
     */
    @Transaction
    suspend fun add(day: String, game: String, answers: Int, correct: Int, explored: Int, playMillis: Long) {
        insertIfMissing(DailyActivity(day, game, 0, 0, 0, 0L))
        addTo(day, game, answers, correct, explored, playMillis)
    }

    /** Every row from [sinceDay] (inclusive, ISO date) on, oldest first. */
    @Query("SELECT * FROM daily_activity WHERE day >= :sinceDay ORDER BY day, game")
    fun observeSince(sinceDay: String): Flow<List<DailyActivity>>

    @Query("DELETE FROM daily_activity")
    suspend fun deleteAll()
}

@Dao
interface StoryDao {
    @Query("SELECT * FROM downloaded_stories ORDER BY id")
    fun observeAll(): Flow<List<DownloadedStory>>

    @Query("SELECT id FROM downloaded_stories")
    suspend fun ids(): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stories: List<DownloadedStory>)

    @Query("DELETE FROM downloaded_stories")
    suspend fun deleteAll()

    /** Swaps the stored set for a new one in one step, so a reader never sees half of each. */
    @Transaction
    suspend fun replaceAll(stories: List<DownloadedStory>) {
        deleteAll()
        insertAll(stories)
    }
}

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM downloaded_flashcards ORDER BY text")
    fun observeAll(): Flow<List<DownloadedFlashcard>>

    @Query("SELECT text FROM downloaded_flashcards")
    suspend fun texts(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(words: List<DownloadedFlashcard>)

    @Query("DELETE FROM downloaded_flashcards")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(words: List<DownloadedFlashcard>) {
        deleteAll()
        insertAll(words)
    }
}
