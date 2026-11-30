package com.example.phonicsgarden.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.data.local.AppDatabase
import com.example.phonicsgarden.data.local.entity.DownloadedFlashcard
import com.example.phonicsgarden.data.local.entity.DownloadedStory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The downloaded stories and flashcard words in a real (in-memory) Room database. */
@RunWith(AndroidJUnit4::class)
class ContentDaoTest {

    private lateinit var db: AppDatabase

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun close() = db.close()

    private fun story(id: Int, title: String = "Story $id") =
        DownloadedStory(id, title, phase = 1, emoji = "🐜", description = "Phase 1", sentences = "A cat sat.\nA dog ran.", pictures = "🐱\n🐶")

    private fun card(text: String) = DownloadedFlashcard(text, units = text.toList().joinToString(" "), emoji = "")

    @Test
    fun stories_comeBackInIdOrder_withTheirLinesIntact() = runBlocking {
        db.storyDao().insertAll(listOf(story(103), story(101)))

        val stories = db.storyDao().observeAll().first()

        assertEquals(listOf(101, 103), stories.map { it.id })
        assertEquals("A cat sat.\nA dog ran.", stories.first().sentences)
    }

    @Test
    fun insertingTheSameStoryAgain_replacesIt() = runBlocking {
        db.storyDao().insertAll(listOf(story(101, "Old title")))
        db.storyDao().insertAll(listOf(story(101, "New title")))

        assertEquals(listOf("New title"), db.storyDao().observeAll().first().map { it.title })
    }

    @Test
    fun replaceAll_swapsTheWholeSetOfStories() = runBlocking {
        db.storyDao().insertAll(listOf(story(101), story(102)))

        db.storyDao().replaceAll(listOf(story(105)))

        assertEquals(listOf(105), db.storyDao().ids())
    }

    @Test
    fun flashcards_areStoredAndReplacedLikeStories() = runBlocking {
        db.flashcardDao().insertAll(listOf(card("flap"), card("grin")))
        assertEquals(listOf("flap", "grin"), db.flashcardDao().texts().sorted())

        db.flashcardDao().replaceAll(listOf(card("clip")))

        assertEquals(listOf("clip"), db.flashcardDao().observeAll().first().map { it.text })
    }

    @Test
    fun deleteAll_emptiesBothTables() = runBlocking {
        db.storyDao().insertAll(listOf(story(101)))
        db.flashcardDao().insertAll(listOf(card("flap")))

        db.storyDao().deleteAll()
        db.flashcardDao().deleteAll()

        assertTrue(db.storyDao().ids().isEmpty())
        assertTrue(db.flashcardDao().texts().isEmpty())
    }
}
