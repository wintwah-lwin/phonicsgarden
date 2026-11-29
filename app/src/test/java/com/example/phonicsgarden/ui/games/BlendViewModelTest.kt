package com.example.phonicsgarden.ui.games

import androidx.lifecycle.SavedStateHandle
import com.example.phonicsgarden.engine.BlendChallengeGenerator
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.FakeActivityRepository
import com.example.phonicsgarden.testutil.FakeSoundEffects
import com.example.phonicsgarden.testutil.FakeTtsSpeaker
import com.example.phonicsgarden.testutil.MainDispatcherRule
import com.example.phonicsgarden.ui.games.blend.BlendViewModel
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
class BlendViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val speaker = FakeTtsSpeaker()
    private val effects = FakeSoundEffects()
    private val activity = FakeActivityRepository()

    private fun viewModel(letters: String? = null, endless: Boolean = false): BlendViewModel {
        val args = buildMap<String, Any?> {
            if (letters != null) put(SoundSelection.ARG_LETTERS, letters)
            if (endless) put(SoundSelection.ARG_ENDLESS, true)
        }
        return BlendViewModel(
            FakeSettingsRepository(), BlendChallengeGenerator(), speaker, effects, activity, SavedStateHandle(args)
        )
    }

    @Test
    fun startsWithAWordToSoundOut_andSaysEachSoundInOrder() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        val challenge = vm.state.value.challenge!!
        assertEquals(challenge.sounds, speaker.spokenTexts) // "p", "i", "n" - not the whole word
        assertEquals(-1, vm.state.value.activeSound)
        assertEquals(1, vm.state.value.questionNumber)
        assertEquals(BlendViewModel.ROUND_LENGTH, vm.state.value.total)
    }

    @Test
    fun aRightPicture_scoresAStar_andSaysTheWholeWord() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val word = vm.state.value.challenge!!.word
        speaker.spokenTexts.clear()

        vm.onPick(word)

        assertEquals(Feedback.CORRECT, vm.state.value.feedback)
        assertEquals(1, vm.state.value.correctCount)
        assertTrue(vm.state.value.locked)
        assertEquals(listOf(word), speaker.spokenTexts)
    }

    @Test
    fun aWrongPicture_isGentle_andDoesNotScore() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val challenge = vm.state.value.challenge!!
        val wrong = challenge.options.first { it != challenge.word }

        vm.onPick(wrong)

        assertEquals(Feedback.TRY_AGAIN, vm.state.value.feedback)
        assertFalse(vm.state.value.locked)
        assertEquals(wrong, vm.state.value.lastPicked)
        advanceUntilIdle()
        // The sounds are played again after a miss.
        assertEquals(challenge.sounds + challenge.sounds, speaker.spokenTexts)
    }

    @Test
    fun rightAfterAMiss_doesNotCountAsAFirstTryStar() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val challenge = vm.state.value.challenge!!

        vm.onPick(challenge.options.first { it != challenge.word })
        vm.onPick(challenge.word)

        assertEquals(0, vm.state.value.correctCount)
        assertEquals(Feedback.CORRECT, vm.state.value.feedback)
    }

    @Test
    fun aRoundIsTenQuestions_thenFinishes() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        repeat(BlendViewModel.ROUND_LENGTH) {
            assertFalse(vm.state.value.finished)
            vm.onPick(vm.state.value.challenge!!.word)
            advanceUntilIdle()
        }

        assertTrue(vm.state.value.finished)
        assertEquals(BlendViewModel.ROUND_LENGTH, vm.state.value.correctCount)
    }

    @Test
    fun onlyUsesWordsTheChosenLettersCanMake() = runTest {
        val vm = viewModel(letters = "s,a,t,p,i,n")
        advanceUntilIdle()

        repeat(8) {
            val word = vm.state.value.challenge!!.word
            assertTrue("$word needs other letters", word.all { it in "satpin" })
            vm.onPick(word)
            advanceUntilIdle()
        }
    }

    @Test
    fun tooFewMatchingWords_fallsBackToEveryWord() = runTest {
        val vm = viewModel(letters = "z")
        advanceUntilIdle()

        assertTrue(vm.state.value.challenge != null)
    }

    @Test
    fun endless_neverFinishes_andHasNoTotal() = runTest {
        val vm = viewModel(endless = true)
        advanceUntilIdle()
        assertTrue(vm.state.value.endless)

        repeat(BlendViewModel.ROUND_LENGTH * 3) {
            vm.onPick(vm.state.value.challenge!!.word)
            advanceUntilIdle()
        }

        assertFalse(vm.state.value.finished)
        assertEquals(0, vm.state.value.total)
        assertEquals(BlendViewModel.ROUND_LENGTH * 3, vm.state.value.correctCount)
    }

    @Test
    fun neverTheSameWordTwiceInARow() = runTest {
        val vm = viewModel(endless = true)
        advanceUntilIdle()

        var previous = vm.state.value.challenge!!.word
        repeat(60) {
            vm.onPick(previous)
            advanceUntilIdle()
            val next = vm.state.value.challenge!!.word
            assertNotEquals(previous, next)
            previous = next
        }
    }

    @Test
    fun replay_saysTheSoundsAgain() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        speaker.spokenTexts.clear()

        vm.playSounds()
        advanceUntilIdle()

        assertEquals(vm.state.value.challenge!!.sounds, speaker.spokenTexts)
    }

    @Test
    fun everyPick_goesInTheDaysHistory_withoutTouchingLetterMastery() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val challenge = vm.state.value.challenge!!
        val wrong = challenge.options.first { !challenge.isCorrect(it) }

        vm.onPick(wrong)
        vm.onPick(challenge.word)

        assertEquals(
            listOf(
                listOf<Any>(BlendViewModel.GAME_NAME, 1, 0, 0),
                listOf<Any>(BlendViewModel.GAME_NAME, 1, 1, 0)
            ),
            activity.recorded
        )
    }
}
