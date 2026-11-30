package com.example.phonicsgarden.ui.games

import com.example.phonicsgarden.ui.games.flashcards.FamilyStatus
import com.example.phonicsgarden.testutil.FakeWordFamilyRepository
import com.example.phonicsgarden.data.repository.WordFamilyResult
import com.example.phonicsgarden.data.repository.AppSettings
import androidx.lifecycle.SavedStateHandle
import com.example.phonicsgarden.engine.FlashcardLevel
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.FakeActivityRepository
import com.example.phonicsgarden.testutil.FakeContentRepository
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
    private val activity = FakeActivityRepository()
    private val content = FakeContentRepository()
    private var family = FakeWordFamilyRepository(WordFamilyResult.Found(listOf("bat", "hat")))

    private fun viewModel(levels: Set<FlashcardLevel>? = null, families: Boolean = false) = FlashcardsViewModel(
        FakeSettingsRepository(AppSettings(wordFamiliesEnabled = families)),
        speaker,
        activity,
        content,
        family,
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

    private fun threeSoundCard(vm: FlashcardsViewModel): com.example.phonicsgarden.engine.FlashcardWord {
        // Move on until a card with exactly three sounds is showing, so the slider maths is easy to follow.
        repeat(200) { if (vm.state.value.word!!.soundCount != 3) vm.next() }
        return vm.state.value.word!!
    }

    @Test
    fun slidingAcrossTheCard_saysEachSoundInOrder_thenTheWholeWord() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.SHORT))
        advanceUntilIdle()
        val word = threeSoundCard(vm)
        speaker.spokenTexts.clear()

        vm.onSlide(0.1f)
        vm.onSlide(0.2f) // same tile: no repeat
        vm.onSlide(0.5f)
        vm.onSlide(0.9f)
        vm.onSlideFinished()
        advanceUntilIdle()

        assertEquals(word.units.map { it.spoken } + word.text, speaker.spokenTexts)
        assertEquals(2, vm.state.value.slideIndex)
    }

    @Test
    fun aFastFingerThatSkipsATile_stillBlendsTheWord() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.SHORT))
        advanceUntilIdle()
        val word = threeSoundCard(vm)
        speaker.spokenTexts.clear()

        vm.onSlide(0.05f)
        vm.onSlide(0.95f) // jumped over the middle tile
        vm.onSlideFinished()
        advanceUntilIdle()

        assertEquals(word.text, speaker.spokenTexts.last())
    }

    @Test
    fun jumpingStraightToTheEnd_doesNotSayTheWord() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.SHORT))
        advanceUntilIdle()
        val word = threeSoundCard(vm)
        speaker.spokenTexts.clear()

        vm.onSlide(0.95f)
        vm.onSlideFinished()
        advanceUntilIdle()

        assertEquals(listOf(word.units.last().spoken), speaker.spokenTexts)
    }

    @Test
    fun letGoInTheMiddle_doesNotSayTheWord() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.SHORT))
        advanceUntilIdle()
        val word = threeSoundCard(vm)
        speaker.spokenTexts.clear()

        vm.onSlide(0.1f)
        vm.onSlide(0.5f)
        vm.onSlideFinished()
        advanceUntilIdle()

        assertFalse(word.text in speaker.spokenTexts)
    }

    @Test
    fun slidingBackToTheStart_beginsTheBlendAgain() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.SHORT))
        advanceUntilIdle()
        val word = threeSoundCard(vm)

        vm.onSlide(0.1f); vm.onSlide(0.5f); vm.onSlide(0.9f)
        vm.onSlide(0.1f) // back to the start without letting go
        vm.onSlideFinished()
        advanceUntilIdle()

        assertFalse(word.text in speaker.spokenTexts)
    }

    @Test
    fun stepButtons_moveOneTileAtATime_andBlendAtTheEnd() = runTest {
        val vm = viewModel(setOf(FlashcardLevel.SHORT))
        advanceUntilIdle()
        val word = threeSoundCard(vm)
        speaker.spokenTexts.clear()

        repeat(3) { vm.onStep(1) }
        advanceUntilIdle()

        assertEquals(word.units.map { it.spoken } + word.text, speaker.spokenTexts)
        vm.onStep(-1)
        assertEquals(1, vm.state.value.slideIndex)
    }

    @Test
    fun aNewCard_putsTheHandleBackAtTheStart() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onSlide(0.9f)

        vm.next()

        assertEquals(0f, vm.state.value.sliderFraction, 0f)
        assertEquals(-1, vm.state.value.slideIndex)
    }

    @Test
    fun tappingASound_andPlayingTheWord_areCountedAsExplored_notAsAnswers() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onTapSound(0)
        vm.playWord()
        advanceUntilIdle()

        assertEquals(
            listOf(
                listOf<Any>(FlashcardsViewModel.GAME_NAME, 0, 0, 1),
                listOf<Any>(FlashcardsViewModel.GAME_NAME, 0, 0, 1)
            ),
            activity.recorded
        )
    }

    @Test
    fun cardsAreDrawnFromTheRepository_soDownloadedWordsCanAppear() = runTest {
        val downloaded = FlashcardWords.create("flap", listOf("f", "l", "a", "p"), "🪁")
        content.wordsFlow.value = listOf(downloaded) // only one word on offer, so it must be the one shown
        val vm = viewModel(setOf(FlashcardLevel.FOUR))
        advanceUntilIdle()

        assertEquals(downloaded, vm.state.value.word)
    }

    @Test
    fun ifTheChosenLevelsMatchNothing_theBuiltInWordsAreUsedInstead() = runTest {
        content.wordsFlow.value = emptyList()
        val vm = viewModel(setOf(FlashcardLevel.LONG))
        advanceUntilIdle()

        assertTrue(vm.state.value.word != null)
    }

    @Test
    fun wordFamilies_areOffUntilAGrownUpTurnsThemOn() = runTest {
        val vm = viewModel(families = false)
        advanceUntilIdle()

        assertEquals(FamilyStatus.HIDDEN, vm.state.value.familyStatus)
        assertTrue(family.asked.isEmpty())
    }

    @Test
    fun wordFamilies_whenOn_areAskedForTheCardOnScreen() = runTest {
        val vm = viewModel(families = true)
        advanceUntilIdle()

        assertEquals(FamilyStatus.READY, vm.state.value.familyStatus)
        assertEquals(listOf("bat", "hat"), vm.state.value.familyWords)
        assertEquals(listOf(vm.state.value.word!!.text), family.asked)
    }

    @Test
    fun wordFamilies_whenTheServiceIsDown_theCardStillWorks() = runTest {
        family = FakeWordFamilyRepository(WordFamilyResult.Unavailable)
        val vm = viewModel(families = true)
        advanceUntilIdle()

        assertEquals(FamilyStatus.OFFLINE, vm.state.value.familyStatus)
        assertTrue(vm.state.value.familyWords.isEmpty())
        assertTrue(vm.state.value.word != null)
    }

    @Test
    fun wordFamilies_whenNothingSuitable_saysSo() = runTest {
        family = FakeWordFamilyRepository(WordFamilyResult.NoneFound)
        val vm = viewModel(families = true)
        advanceUntilIdle()

        assertEquals(FamilyStatus.NONE, vm.state.value.familyStatus)
    }

    @Test
    fun wordFamilies_areAskedAgainForTheNextCard() = runTest {
        val vm = viewModel(families = true)
        advanceUntilIdle()

        vm.next()
        advanceUntilIdle()

        assertEquals(2, family.asked.size)
        assertEquals(vm.state.value.word!!.text, family.asked.last())
    }

    @Test
    fun tappingAFamilyWord_saysIt_andCountsItAsExplored() = runTest {
        val vm = viewModel(families = true)
        advanceUntilIdle()

        vm.onTapFamilyWord("bat")
        advanceUntilIdle()

        assertEquals(listOf("bat"), speaker.spokenTexts)
        assertTrue(activity.recorded.isNotEmpty())
    }
}
