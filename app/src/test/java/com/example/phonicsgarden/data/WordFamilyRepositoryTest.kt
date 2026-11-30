package com.example.phonicsgarden.data

import com.example.phonicsgarden.data.remote.DatamuseApi
import com.example.phonicsgarden.data.repository.WordFamilyRepositoryImpl
import com.example.phonicsgarden.data.repository.WordFamilyResult
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** The word-family repository against a real HTTP server (MockWebServer): real request, real JSON. */
class WordFamilyRepositoryTest {

    private val server = MockWebServer()

    @Before
    fun start() {
        server.start()
    }

    @After
    fun stop() {
        runCatching { server.shutdown() }
    }

    private fun repository(): WordFamilyRepositoryImpl {
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        return WordFamilyRepositoryImpl(retrofit.create(DatamuseApi::class.java))
    }

    private fun json(body: String) = MockResponse().setResponseCode(200).setBody(body)

    private val catFamily = """
        [
          {"word":"cat","score":100,"tags":["f:20.5"]},
          {"word":"bat","score":90,"tags":["f:12.0"]},
          {"word":"hat","score":80,"tags":["f:8.0"]},
          {"word":"gat","score":1,"tags":["f:0.3"]},
          {"word":"sat","score":70}
        ]
    """.trimIndent()

    @Test
    fun asksForTheEndingOfTheWord_withFrequency_andKeepsOnlySuitableWords() = runBlocking {
        server.enqueue(json(catFamily))

        val result = repository().familyOf("cat")

        val request = server.takeRequest()
        assertEquals("/words", request.requestUrl!!.encodedPath)
        assertEquals("*at", request.requestUrl!!.queryParameter("sp"))
        assertEquals("f", request.requestUrl!!.queryParameter("md"))
        // cat is the card itself, gat is too rare, and sat has no frequency tag.
        assertEquals(WordFamilyResult.Found(listOf("bat", "hat")), result)
    }

    @Test
    fun sendsNothingExceptThePattern() = runBlocking {
        server.enqueue(json(catFamily))

        repository().familyOf("cat")

        val url = server.takeRequest().requestUrl!!
        assertEquals(setOf("sp", "md", "max"), url.queryParameterNames)
    }

    @Test
    fun remembersAnswers_soTheSameWordIsOnlyAskedOnce() = runBlocking {
        server.enqueue(json(catFamily))
        val repository = repository()

        repository.familyOf("cat")
        val again = repository.familyOf("cat")

        assertEquals(1, server.requestCount)
        assertEquals(WordFamilyResult.Found(listOf("bat", "hat")), again)
    }

    @Test
    fun anEmptyAnswer_meansNoneFound() = runBlocking {
        server.enqueue(json("[]"))

        assertEquals(WordFamilyResult.NoneFound, repository().familyOf("cat"))
    }

    @Test
    fun aFailingService_isUnavailable_andIsNotRemembered() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(json(catFamily))
        val repository = repository()

        assertEquals(WordFamilyResult.Unavailable, repository.familyOf("cat"))
        assertEquals(WordFamilyResult.Found(listOf("bat", "hat")), repository.familyOf("cat"))
    }

    @Test
    fun badJson_isUnavailable() = runBlocking {
        server.enqueue(json("this is not json"))

        assertEquals(WordFamilyResult.Unavailable, repository().familyOf("cat"))
    }

    @Test
    fun aWordWithNoVowel_isNotAskedAbout() = runBlocking {
        assertEquals(WordFamilyResult.NoneFound, repository().familyOf("shh"))
        assertEquals(0, server.requestCount)
    }
}
