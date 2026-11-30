package com.example.phonicsgarden.data

import com.example.phonicsgarden.data.local.SeedStories
import com.example.phonicsgarden.data.remote.ContentApi
import com.example.phonicsgarden.data.repository.ContentRepositoryImpl
import com.example.phonicsgarden.data.repository.ContentSyncResult
import com.example.phonicsgarden.data.repository.DownloadedContentCounts
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.testutil.FakeFlashcardDao
import com.example.phonicsgarden.testutil.FakeStoryDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * The content repository against a real HTTP server (MockWebServer) and in-memory tables: the
 * request is genuinely made, the JSON genuinely parsed, and the result genuinely stored.
 */
class ContentRepositoryTest {

    private val server = MockWebServer()
    private val storyDao = FakeStoryDao()
    private val flashcardDao = FakeFlashcardDao()

    private var storiesResponse = ok(STORIES_JSON)
    private var flashcardsResponse = ok(FLASHCARDS_JSON)
    private val requests = mutableListOf<RecordedRequest>()

    @Before
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request
                return when {
                    request.path.orEmpty().endsWith("/stories.json") -> storiesResponse
                    request.path.orEmpty().endsWith("/flashcards.json") -> flashcardsResponse
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()
    }

    @After
    fun stop() {
        runCatching { server.shutdown() }
    }

    private fun ok(body: String) = MockResponse().setResponseCode(200).setBody(body)

    private fun repository(): ContentRepositoryImpl {
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        return ContentRepositoryImpl(retrofit.create(ContentApi::class.java), storyDao, flashcardDao)
    }

    // --- Fetching and storing -------------------------------------------------------------------

    @Test
    fun `sync downloads both packs, validates them and stores them`() = runBlocking {
        val result = repository().sync()

        assertEquals(ContentSyncResult.Success(storiesAdded = 1, flashcardsAdded = 2, rejected = 0), result)
        assertEquals(listOf(101), storyDao.ids())
        assertEquals(setOf("flap", "chick"), flashcardDao.texts().toSet())
    }

    @Test
    fun `sync asks for the right files with plain GET requests that carry nothing about the child`() = runBlocking {
        repository().sync()

        val paths = requests.map { it.path }.toSet()
        assertEquals(
            setOf(
                "/${ContentApi.REPO_PATH}/content/stories.json",
                "/${ContentApi.REPO_PATH}/content/flashcards.json"
            ),
            paths
        )
        requests.forEach { request ->
            assertEquals("GET", request.method)
            assertEquals(0L, request.bodySize)
            assertNull(request.getHeader("Authorization"))
            assertNull(request.getHeader("Cookie"))
        }
    }

    @Test
    fun `fields the app does not know about are ignored`() = runBlocking {
        storiesResponse = ok(STORIES_JSON.replace("\"version\": 1", "\"version\": 1, \"futureField\": [1, 2, 3]"))

        assertTrue(repository().sync() is ContentSyncResult.Success)
        assertEquals(listOf(101), storyDao.ids())
    }

    @Test
    fun `syncing again with the same content adds nothing new`() = runBlocking {
        val repository = repository()
        repository.sync()

        val second = repository.sync() as ContentSyncResult.Success

        assertEquals(0, second.storiesAdded)
        assertEquals(0, second.flashcardsAdded)
        assertEquals(1, storyDao.ids().size) // replaced, not duplicated
    }

    @Test
    fun `a story removed from the pack disappears after the next sync`() = runBlocking {
        val repository = repository()
        repository.sync()
        storiesResponse = ok(
            """{"version":2,"stories":[{"id":102,"title":"Kim and the Mop","phase":2,"emoji":"🧹",
               "description":"Phase 2 story","sentences":["Kim has a mop."],"pictures":["👧🧹"]}]}"""
        )

        repository.sync()

        assertEquals(listOf(102), storyDao.ids())
    }

    // --- Validation -----------------------------------------------------------------------------

    @Test
    fun `entries that fail validation are counted and never stored`() = runBlocking {
        storiesResponse = ok(
            """{"version":1,"stories":[
                {"id":101,"title":"Good Story","phase":1,"emoji":"🐜","description":"","sentences":["A cat sat."],"pictures":[]},
                {"id":1,"title":"Takes over a built-in id","phase":1,"emoji":"🐜","description":"","sentences":["A cat sat."],"pictures":[]},
                {"id":103,"title":"Bad Text","phase":1,"emoji":"🐜","description":"","sentences":["Visit <b>us</b> 24/7"],"pictures":[]}
            ]}"""
        )

        val result = repository().sync() as ContentSyncResult.Success

        assertEquals(1, result.storiesAdded)
        assertEquals(2, result.rejected)
        assertEquals(listOf(101), storyDao.ids())
    }

    @Test
    fun `flashcard words the app already has are not stored again`() = runBlocking {
        flashcardsResponse = ok("""{"version":1,"words":[{"text":"cat","units":"c a t","emoji":"🐱"}]}""")

        val result = repository().sync() as ContentSyncResult.Success

        assertEquals(0, result.flashcardsAdded)
        assertEquals(1, result.rejected)
        assertTrue(flashcardDao.texts().isEmpty())
    }

    @Test
    fun `a pack with nothing usable in it does not wipe what is already stored`() = runBlocking {
        val repository = repository()
        repository.sync()
        storiesResponse = ok("""{"version":3,"stories":[{"id":1,"title":"Bad","phase":9,"emoji":"x","sentences":["1"]}]}""")
        flashcardsResponse = ok("""{"version":3,"words":[]}""")

        repository.sync()

        assertEquals(listOf(101), storyDao.ids())
        assertEquals(2, flashcardDao.texts().size)
    }

    // --- Failures -------------------------------------------------------------------------------

    @Test
    fun `server errors give Failed and change nothing`() = runBlocking {
        storiesResponse = MockResponse().setResponseCode(500)
        flashcardsResponse = MockResponse().setResponseCode(404)

        assertEquals(ContentSyncResult.Failed, repository().sync())
        assertTrue(storyDao.ids().isEmpty())
    }

    @Test
    fun `unreadable json gives Failed instead of crashing`() = runBlocking {
        storiesResponse = ok("this is not json")
        flashcardsResponse = ok("""{"words": "should be a list"}""")

        assertEquals(ContentSyncResult.Failed, repository().sync())
    }

    @Test
    fun `no connection gives Failed instead of crashing`() = runBlocking {
        val repository = repository()
        server.shutdown()

        assertEquals(ContentSyncResult.Failed, repository.sync())
    }

    @Test
    fun `if one pack is unavailable the other is still used`() = runBlocking {
        storiesResponse = MockResponse().setResponseCode(503)

        val result = repository().sync() as ContentSyncResult.Success

        assertEquals(0, result.storiesAdded)
        assertEquals(2, result.flashcardsAdded)
        assertTrue(storyDao.ids().isEmpty())
        assertEquals(2, flashcardDao.texts().size)
    }

    // --- What the screens read ------------------------------------------------------------------

    @Test
    fun `before any download the built-in content is all there is`() = runBlocking {
        val repository = repository()

        assertEquals(SeedStories.stories, repository.observeStories().first())
        assertEquals(FlashcardWords.all, repository.observeFlashcardWords().first())
        assertEquals(DownloadedContentCounts(0, 0), repository.observeDownloadedCounts().first())
    }

    @Test
    fun `downloaded stories join the built-in ones, grouped by phase`() = runBlocking {
        val repository = repository()
        repository.sync()

        val stories = repository.observeStories().first()

        assertEquals(SeedStories.stories.size + 1, stories.size)
        assertEquals(stories.map { it.phase }, stories.map { it.phase }.sorted())
        val downloaded = stories.single { it.id == 101 }
        assertEquals(listOf("Sam sat in the sun.", "An ant sat on his hat."), downloaded.sentences)
        assertEquals(listOf("🧒☀️", "🐜🎩"), downloaded.pictures)
    }

    @Test
    fun `a downloaded story without pictures has an empty picture list`() = runBlocking {
        storiesResponse = ok(
            """{"version":1,"stories":[{"id":150,"title":"No Pictures","phase":1,"emoji":"🐜",
               "description":"","sentences":["A cat sat."],"pictures":[]}]}"""
        )
        val repository = repository()
        repository.sync()

        assertEquals(emptyList<String>(), repository.observeStories().first().single { it.id == 150 }.pictures)
    }

    @Test
    fun `downloaded flashcards are ready to play with each tile's sound`() = runBlocking {
        val repository = repository()
        repository.sync()

        val words = repository.observeFlashcardWords().first()
        val flap = words.single { it.text == "flap" }

        assertEquals(FlashcardWords.all.size + 2, words.size)
        assertEquals(listOf("f", "l", "a", "p"), flap.units.map { it.text })
        val sheep = words.single { it.text == "chick" }
        assertEquals(listOf("ch", "i", "ck"), sheep.units.map { it.text })
        assertEquals(listOf("chuh", "i", "k"), sheep.units.map { it.spoken })
    }

    @Test
    fun `the counts follow what was downloaded`() = runBlocking {
        val repository = repository()
        repository.sync()

        assertEquals(DownloadedContentCounts(stories = 1, flashcards = 2), repository.observeDownloadedCounts().first())
    }

    private companion object {
        const val STORIES_JSON = """{
          "version": 1,
          "stories": [
            {"id": 101, "title": "Sam and the Ant", "phase": 1, "emoji": "🐜",
             "description": "Phase 1 story (s, a, t, p, i, n)",
             "sentences": ["Sam sat in the sun.", "An ant sat on his hat."],
             "pictures": ["🧒☀️", "🐜🎩"]}
          ]
        }"""

        const val FLASHCARDS_JSON = """{
          "version": 1,
          "words": [
            {"text": "flap", "units": "f l a p", "emoji": "🪁"},
            {"text": "chick", "units": "ch i ck", "emoji": "🐥"}
          ]
        }"""
    }
}
