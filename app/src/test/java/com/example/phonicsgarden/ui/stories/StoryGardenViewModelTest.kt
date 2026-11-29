package com.example.phonicsgarden.ui.stories

import com.example.phonicsgarden.data.local.SeedStories
import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.engine.ReadAlong
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.MainDispatcherRule
import com.example.phonicsgarden.util.Speaker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    private fun viewModel(phase: Int = 3, sound: Boolean = true) =
        StoryGardenViewModel(FakeSettingsRepository(AppSettings(phase = phase, soundEnabled = sound)), speaker)

    @Test
    fun onlyUnlockedStoriesAreShown_andTheRestAreCounted() = runTest {
        val vm = viewModel(phase = 1)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.stories.all { it.phase <= 1 })
        assertEquals(SeedStories.stories.size - state.stories.size, state.lockedCount)
        assertTrue(state.lockedCount > 0)
        assertEquals(state.stories.first(), state.selectedStory)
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
    fun tappingAWord_speaksOnlyTheWord_andHighlightsOnlyThatPosition() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onWordTapped(WordPosition(0, 1), "sat")

        assertEquals(listOf("sat"), speaker.spoken)
        assertEquals(WordPosition(0, 1), vm.state.value.highlight)
        // The same word elsewhere in the story is not highlighted.
        assertTrue(vm.state.value.highlight != WordPosition(1, 1))
    }

    @Test
    fun tappedWordHighlight_clearsAfterAMoment() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onWordTapped(WordPosition(0, 0), "Pat")
        advanceTimeBy(StoryGardenViewModel.TAP_HIGHLIGHT_MS + 1)

        assertNull(vm.state.value.highlight)
    }

    @Test
    fun punctuationOnlyToken_isIgnored() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onWordTapped(WordPosition(0, 0), "!!")

        assertTrue(speaker.spoken.isEmpty())
        assertNull(vm.state.value.highlight)
    }

    @Test
    fun readSentence_speaksItWhole_andHighlightsEachWordInOrder() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val sentence = vm.state.value.selectedStory.sentences[0]
        val durations = ReadAlong.durations(sentence)

        vm.readSentence(0)
        assertEquals(listOf(sentence), speaker.spoken)
        assertEquals(0, vm.state.value.readingSentence)
        assertEquals(WordPosition(0, 0), vm.state.value.highlight)

        advanceTimeBy(durations[0] + 1)
        assertEquals(WordPosition(0, 1), vm.state.value.highlight)

        advanceUntilIdle()
        assertNull(vm.state.value.highlight)
        assertNull(vm.state.value.readingSentence)
        assertFalse(vm.state.value.isReading)
    }

    @Test
    fun readStory_readsEverySentenceInOrder_thenStops() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.readStory()
        assertTrue(vm.state.value.readingAll)
        advanceUntilIdle()

        assertEquals(vm.state.value.selectedStory.sentences, speaker.spoken)
        assertFalse(vm.state.value.isReading)
    }

    @Test
    fun stopReading_silencesTheVoice_andClearsTheHighlight() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.readStory()

        vm.stopReading()
        advanceUntilIdle()

        assertTrue(speaker.stops > 0)
        assertFalse(vm.state.value.isReading)
        assertNull(vm.state.value.highlight)
        assertEquals(1, speaker.spoken.size) // nothing more was read after stopping
    }

    @Test
    fun choosingAnotherStory_stopsReading() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.readStory()

        vm.selectStory(vm.state.value.stories.last())

        assertFalse(vm.state.value.isReading)
        assertEquals(vm.state.value.stories.last(), vm.state.value.selectedStory)
    }

    @Test
    fun withSoundOff_nothingIsSpoken_butTheHighlightStillMoves() = runTest {
        val vm = viewModel(sound = false)
        advanceUntilIdle()

        vm.readSentence(0)

        assertTrue(speaker.spoken.isEmpty())
        assertEquals(WordPosition(0, 0), vm.state.value.highlight)
    }
}
