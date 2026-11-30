package com.example.phonicsgarden.ui.stories

import com.example.phonicsgarden.data.local.PhonicsStory
import com.example.phonicsgarden.data.local.SeedStories
import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.engine.StoryText
import com.example.phonicsgarden.testutil.FakeContentRepository
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.MainDispatcherRule
import com.example.phonicsgarden.util.Speaker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StoryGardenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class RecordingSpeaker : Speaker {
        val spoken = mutableListOf<String>()
        var stops = 0
        override fun speak(text: String) { spoken += text }
        override fun stop() { stops++ }
    }

    private val speaker = RecordingSpeaker()

    private val content = FakeContentRepository()

    private fun viewModel(sound: Boolean = true) =
        StoryGardenViewModel(FakeSettingsRepository(AppSettings(soundEnabled = sound)), speaker, content)

    private val firstStory = SeedStories.stories.first() // "Pat sat on a mat." and more
    private val wordCount = StoryText.words(firstStory.sentences).size

    @Test
    fun everyStoryIsAvailableFromTheStart_atTheFirstWord() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(SeedStories.stories, state.stories)
        assertEquals(firstStory, state.selectedStory)
        assertEquals(0, state.current)
        assertEquals(0f, state.fraction, 0f)
    }

    @Test
    fun everyStoryIsPlayable_andPicturesMatchSentences() {
        assertEquals(SeedStories.stories.size, SeedStories.stories.map { it.id }.distinct().size)
        SeedStories.stories.forEach { story ->
            assertTrue(story.sentences.isNotEmpty())
            if (story.pictures.isNotEmpty()) assertEquals(story.title, story.sentences.size, story.pictures.size)
        }
    }

    @Test
    fun slidingAlongTheStory_movesThroughTheWords_silentlyByDefault() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onSlide(0.5f)
        val middle = vm.state.value.current
        vm.onSlide(1f)

        assertTrue(middle in 1 until wordCount - 1)
        assertEquals(wordCount - 1, vm.state.value.current)
        assertEquals(1f, vm.state.value.fraction, 0f)
        assertTrue(speaker.spoken.isEmpty()) // the child reads; nothing is said
    }

    @Test
    fun withWordsOn_eachNewWordIsSaidOnce_withoutPunctuation() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.toggleSpeakWhileSliding()

        vm.onSlide(0f)          // still on the first word, nothing new
        vm.onSlide(0.02f)
        vm.onSlide(0.99f)       // the last word, "mat."

        assertFalse(speaker.spoken.any { it.contains('.') })
        assertEquals("mat", speaker.spoken.last())
        assertTrue(speaker.spoken.zipWithNext().all { (a, b) -> a != b }) // no word said twice in a row
    }

    @Test
    fun theStepButtons_moveOneWord_andStayInsideTheStory() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onStep(-1)
        assertEquals(0, vm.state.value.current)

        vm.onStep(1)
        vm.onStep(1)
        assertEquals(2, vm.state.value.current)

        repeat(wordCount + 5) { vm.onStep(1) }
        assertEquals(wordCount - 1, vm.state.value.current)
    }

    @Test
    fun tappingAWord_saysIt_andMovesTheHandleThere() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onWordTapped(1) // "sat"

        assertEquals(listOf("sat"), speaker.spoken)
        assertEquals(1, vm.state.value.current)
        val tapped = vm.state.value.fraction
        vm.onSlide(tapped)
        assertEquals(1, vm.state.value.current) // the handle really is on that word
    }

    @Test
    fun tappingTheWordWithAFullStop_saysItWithoutThePunctuation() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onWordTapped(4) // "mat."

        assertEquals(listOf("mat"), speaker.spoken)
    }

    @Test
    fun tappingAWordThatDoesNotExist_doesNothing() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onWordTapped(999)

        assertTrue(speaker.spoken.isEmpty())
        assertEquals(0, vm.state.value.current)
    }

    @Test
    fun choosingAnotherStory_startsItFromTheBeginning() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onSlide(0.9f)
        val other = SeedStories.stories.last()

        vm.selectStory(other)

        assertEquals(other, vm.state.value.selectedStory)
        assertEquals(0, vm.state.value.current)
        assertEquals(0f, vm.state.value.fraction, 0f)
        val lastWord = StoryText.words(other.sentences).size - 1
        vm.onSlide(1f)
        assertEquals(lastWord, vm.state.value.current) // the slider follows the new story
    }

    @Test
    fun restart_goesBackToTheFirstWord() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onSlide(0.8f)

        vm.restart()

        assertEquals(0, vm.state.value.current)
        assertEquals(0f, vm.state.value.fraction, 0f)
    }

    @Test
    fun readToMe_readsEverySentence_andSlidesTheHandleToTheEnd() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.readStory()
        assertTrue(vm.state.value.readingAll)
        advanceUntilIdle()

        assertEquals(firstStory.sentences, speaker.spoken)
        assertEquals(wordCount - 1, vm.state.value.current)
        assertFalse(vm.state.value.readingAll)
    }

    @Test
    fun readToMe_movesTheHandleWordByWord() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.readStory()
        advanceTimeBy(1)
        val first = vm.state.value.current
        advanceTimeBy(2_000)

        assertTrue(vm.state.value.current > first)
        assertTrue(vm.state.value.readingAll)
    }

    @Test
    fun slidingWhileBeingRead_stopsTheReading_theChildIsInCharge() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.readStory()
        advanceTimeBy(500)

        vm.onSlide(0.1f)
        advanceUntilIdle()

        assertFalse(vm.state.value.readingAll)
        assertTrue(speaker.stops > 0)
        assertEquals(vm.state.value.current, StoryText.track(StoryText.words(firstStory.sentences)).indexAt(0.1f))
    }

    @Test
    fun stopButton_silencesTheVoice() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.readStory()
        advanceTimeBy(300)

        vm.stopReading()

        assertFalse(vm.state.value.readingAll)
        assertTrue(speaker.stops > 0)
    }

    @Test
    fun whenSoundIsOffInSettings_nothingIsSaid_butTheHandleStillMoves() = runTest {
        val vm = viewModel(sound = false)
        advanceUntilIdle()

        vm.onWordTapped(2)
        vm.readStory()
        advanceUntilIdle()

        assertTrue(speaker.spoken.isEmpty())
        assertEquals(wordCount - 1, vm.state.value.current)
    }

    @Test
    fun downloadedStories_appearInTheListAlongsideTheBuiltInOnes() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val downloaded = PhonicsStory(101, "Sam and the Ant", 1, "🐜", "Phase 1 story", listOf("Sam sat in the sun."), listOf("🧒☀️"))

        content.storiesFlow.value = SeedStories.stories + downloaded
        advanceUntilIdle()

        assertTrue(downloaded in vm.state.value.stories)
        assertEquals(SeedStories.stories.size + 1, vm.state.value.stories.size)
    }

    @Test
    fun aDownloadedStory_canBeSelectedAndRead() = runTest {
        val vm = viewModel()
        val downloaded = PhonicsStory(101, "Sam and the Ant", 1, "🐜", "Phase 1 story", listOf("Sam sat in the sun."), emptyList())
        content.storiesFlow.value = SeedStories.stories + downloaded
        advanceUntilIdle()

        vm.selectStory(downloaded)
        vm.onWordTapped(0)

        assertEquals(downloaded, vm.state.value.selectedStory)
        assertEquals("Sam", speaker.spoken.last())
    }

    @Test
    fun theStoryBeingReadStaysSelected_whenTheListChanges() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val second = SeedStories.stories[1]
        vm.selectStory(second)

        content.storiesFlow.value = SeedStories.stories.reversed()
        advanceUntilIdle()

        assertEquals(second, vm.state.value.selectedStory)
    }
}
