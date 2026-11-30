package com.example.phonicsgarden.data

import com.example.phonicsgarden.data.remote.FlashcardPackDto
import com.example.phonicsgarden.data.remote.StoryPackDto
import com.example.phonicsgarden.engine.ContentValidator
import com.example.phonicsgarden.engine.FlashcardEntry
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.engine.StoryEntry
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The content files published from this repository in the content folder must pass the same checks the
 * app applies to them, otherwise the app would quietly throw away what we publish. Gradle runs unit
 * tests from the `app` folder, so the files are one level up.
 */
class ContentFilesTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun contentFile(name: String): File {
        val file = File("../content/$name")
        assertTrue("${file.absolutePath} is missing", file.exists())
        return file
    }

    @Test
    fun `every published story passes validation`() {
        val pack = json.decodeFromString<StoryPackDto>(contentFile("stories.json").readText())

        val result = ContentValidator.validateStories(
            pack.stories.map { StoryEntry(it.id, it.title, it.phase, it.emoji, it.description, it.sentences, it.pictures) }
        )

        assertTrue(pack.stories.isNotEmpty())
        assertEquals("stories rejected", 0, result.rejected)
    }

    @Test
    fun `every published flashcard word passes validation and is new`() {
        val pack = json.decodeFromString<FlashcardPackDto>(contentFile("flashcards.json").readText())

        val result = ContentValidator.validateFlashcards(
            entries = pack.words.map { FlashcardEntry(it.text, it.units.trim().split(Regex("\\s+")), it.emoji) },
            alreadyHave = FlashcardWords.all.map { it.text }.toSet()
        )

        assertTrue(pack.words.isNotEmpty())
        assertEquals("flashcard words rejected", 0, result.rejected)
    }
}
