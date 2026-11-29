package com.example.phonicsgarden.ui.games

import androidx.lifecycle.SavedStateHandle
import com.example.phonicsgarden.engine.FlashcardLevel
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.FakeTtsSpeaker
import com.example.phonicsgarden.testutil.MainDispatcherRule
import com.example.phonicsgarden.ui.games.flashcards.ARG_LEVELS
import com.example.phonicsgarden.ui.games.flashcards.FlashcardsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FlashcardsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val speaker = FakeTtsSpeaker()

    private fun viewModel(levels: Set<FlashcardLevel>? = null) = FlashcardsViewModel(
        FakeSettingsRepository(),
        speaker,
        SavedStateHandle(if (levels == null) emptyMap() else mapOf(ARG_LEVELS to FlashcardWords.encode(levels)))
    )

    @Test
    fun startsWithOneCard_andNothingToGoBackTo() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.word != null)
        assertEquals(1, vm.state.value.cardNumber)
        assertFalse(vm.state.value.canGoBack)
    }

    @Test
    fun onlyShowsWordsFromTheChosenLevels() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.FOUR, FlashcardLevel.FIVE))
        advanceUntilIdle()

        repeat(80) {
            assertTrue(vm.state.value.word!!.soundCount in 4..5)
            vm.next()
        }
    }

    @Test
    fun tappingATile_saysThatSound_andLightsItUpBriefly() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.SHORT))
        advanceUntilIdle()
        val word = vm.state.value.word!!

        vm.onTapSound(1)

        assertEquals(listOf(word.units[1].spoken), speaker.spokenTexts)
        assertEquals(1, vm.state.value.activeUnit)
        advanceUntilIdle()
        assertEquals(-1, vm.state.value.activeUnit)
    }

    @Test
    fun tappingATile_thatDoesNotExist_doesNothing() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onTapSound(99)

        assertTrue(speaker.spokenTexts.isEmpty())
    }

    @Test
    fun playButton_saysTheWholeWord() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val word = vm.state.value.word!!

        vm.playWord()

        assertEquals(listOf(word.text), speaker.spokenTexts)
        assertTrue(vm.state.value.wordPlaying)
        advanceUntilIdle()
        assertFalse(vm.state.value.wordPlaying)
    }

    @Test
    fun cardsGoOnForever_andNeverRepeatBackToBack() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        var previous = vm.state.value.word
        repeat(400) {
            vm.next()
            val current = vm.state.value.word
            assertNotEquals(previous, current)
            previous = current
        }
        assertEquals(401, vm.state.value.cardNumber)
    }

    @Test
    fun wholePoolComesRoundBeforeAnyWordRepeats() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.LONG))
        advanceUntilIdle()
        val size = FlashcardWords.forLevels(setOf(FlashcardLevel.LONG)).size

        val seen = mutableSetOf(vm.state.value.word!!.text)
        repeat(size - 1) {
            vm.next()
            seen += vm.state.value.word!!.text
        }

        assertEquals(size, seen.size)
    }

    @Test
    fun back_returnsToThePreviousCard_andNextWalksForwardAgain() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val first = vm.state.value.word
        vm.next()
        val second = vm.state.value.word

        vm.previous()
        assertEquals(first, vm.state.value.word)
        assertFalse(vm.state.value.canGoBack)

        vm.next()
        assertEquals(second, vm.state.value.word) // goes forward through history, not a new word
        assertTrue(vm.state.value.canGoBack)
    }

    @Test
    fun back_onTheFirstCard_doesNothing() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val first = vm.state.value.word

        vm.previous()

        assertEquals(first, vm.state.value.word)
        assertEquals(1, vm.state.value.cardNumber)
    }
}
