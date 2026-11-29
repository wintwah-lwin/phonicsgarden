package com.example.phonicsgarden.ui.games

import androidx.lifecycle.SavedStateHandle
import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.engine.SoundMatchGenerator
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.testutil.FakeProgressRepository
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.FakeSoundEffects
import com.example.phonicsgarden.testutil.FakeTtsSpeaker
import com.example.phonicsgarden.testutil.FakeWordRepository
import com.example.phonicsgarden.testutil.MainDispatcherRule
import com.example.phonicsgarden.ui.games.soundmatch.SoundMatchViewModel
import com.example.phonicsgarden.util.SoundEffect
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SoundMatchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val progress = FakeProgressRepository()
    private val speaker = FakeTtsSpeaker()
    private val effects = FakeSoundEffects()

    private fun viewModel(letters: String? = null, endless: Boolean = false): SoundMatchViewModel {
        val args = buildMap<String, Any?> {
            if (letters != null) put(SoundSelection.ARG_LETTERS, letters)
            if (endless) put(SoundSelection.ARG_ENDLESS, true)
        }
        return SoundMatchViewModel(
            FakeWordRepository(), progress, FakeSettingsRepository(), SoundMatchGenerator(),
            speaker, effects, SavedStateHandle(args)
        )
    }

    @Test
    fun showsALetterAndThreeBirds_withNothingPickedYet() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(3, state.challenge!!.options.size)
        assertNull(state.selected)
        assertFalse(state.canCheck)
        assertEquals(SoundMatchViewModel.ROUND_LENGTH, state.total)
    }

    @Test
    fun tappingABird_playsItsSound_andPicksIt() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val bird = vm.state.value.challenge!!.options.first()

        vm.onListen(bird.key)

        assertEquals(listOf(bird.sound), speaker.spokenTexts)
        assertEquals(bird.key, vm.state.value.selected)
        assertEquals(bird.key, vm.state.value.singing)
        assertTrue(vm.state.value.canCheck)

        advanceUntilIdle()
        assertNull(vm.state.value.singing) // the bird stops singing by itself
        assertEquals(bird.key, vm.state.value.selected)
    }

    @Test
    fun checkWithNothingPicked_doesNothing() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onCheck()

        assertNull(vm.state.value.feedback)
        assertTrue(progress.recordedAttempts.isEmpty())
    }

    @Test
    fun theRightBird_celebratesWithSparkleAndChime_andScores() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val challenge = vm.state.value.challenge!!

        vm.onListen(challenge.letter)
        vm.onCheck()

        assertEquals(Feedback.CORRECT, vm.state.value.feedback)
        assertEquals(1, vm.state.value.correctCount)
        assertTrue(vm.state.value.locked)
        assertTrue(SoundEffect.SPARKLE in effects.played)
        assertTrue(SoundEffect.CHIME in effects.played)
        assertEquals(Triple(challenge.graphemeId, "sound_match", true), progress.recordedAttempts.single())
    }

    @Test
    fun aWrongBird_isGentle_fadesItAndLetsTheChildTryAgain() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val challenge = vm.state.value.challenge!!
        val wrong = challenge.options.first { !challenge.isCorrect(it.key) }

        vm.onListen(wrong.key)
        vm.onCheck()

        val state = vm.state.value
        assertEquals(Feedback.TRY_AGAIN, state.feedback)
        assertEquals(setOf(wrong.key), state.missed)
        assertNull(state.selected)
        assertFalse(state.locked)
        assertEquals(0, state.correctCount)
        assertTrue(SoundEffect.SOFT in effects.played)
        assertEquals(false, progress.recordedAttempts.single().third)
    }

    @Test
    fun rightAfterAMiss_givesNoFirstTryStar_butStillMovesOn() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val challenge = vm.state.value.challenge!!
        val wrong = challenge.options.first { !challenge.isCorrect(it.key) }

        vm.onListen(wrong.key); vm.onCheck()
        vm.onListen(challenge.letter); vm.onCheck()

        assertEquals(Feedback.CORRECT, vm.state.value.feedback)
        assertEquals(0, vm.state.value.correctCount)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.questionNumber)
        assertTrue(vm.state.value.missed.isEmpty()) // a new question starts fresh
    }

    @Test
    fun aRoundIsTenQuestions_thenFinishes() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        repeat(SoundMatchViewModel.ROUND_LENGTH) {
            assertFalse(vm.state.value.finished)
            vm.onListen(vm.state.value.challenge!!.letter)
            vm.onCheck()
            advanceUntilIdle()
        }

        assertTrue(vm.state.value.finished)
        assertEquals(SoundMatchViewModel.ROUND_LENGTH, vm.state.value.correctCount)
        assertTrue(SoundEffect.FANFARE in effects.played)
    }

    @Test
    fun onlyAsksAboutTheChosenSounds() = runTest {
        val vm = viewModel(letters = "a,e,i,o,u")
        advanceUntilIdle()

        repeat(SoundMatchViewModel.ROUND_LENGTH) {
            val challenge = vm.state.value.challenge!!
            assertTrue(challenge.letter in setOf("a", "e", "i", "o", "u"))
            assertTrue(challenge.options.all { it.key in setOf("a", "e", "i", "o", "u") })
            vm.onListen(challenge.letter); vm.onCheck()
            advanceUntilIdle()
        }
    }

    @Test
    fun withOnlyCAndKChosen_stillOffersThreeBirds() = runTest {
        val vm = viewModel(letters = "c,k")
        advanceUntilIdle()

        assertEquals(3, vm.state.value.challenge!!.options.size)
    }

    @Test
    fun digraphMode_usesDigraphSoundsOnly() = runTest {
        val vm = viewModel(letters = "sh,ch")
        advanceUntilIdle()

        val digraphs = SeedData.graphemes.filter { SoundSelection.modeOf(it) == SoundSelection.Mode.DIGRAPHS }
            .map { it.letter }.toSet()
        val challenge = vm.state.value.challenge!!
        assertTrue(challenge.letter in digraphs)
        assertTrue(challenge.options.all { it.key in digraphs })
    }

    @Test
    fun endless_neverFinishes_andHasNoTotal() = runTest {
        val vm = viewModel(endless = true)
        advanceUntilIdle()
        assertTrue(vm.state.value.endless)

        repeat(SoundMatchViewModel.ROUND_LENGTH * 2) {
            vm.onListen(vm.state.value.challenge!!.letter)
            vm.onCheck()
            advanceUntilIdle()
        }

        assertFalse(vm.state.value.finished)
        assertEquals(0, vm.state.value.total)
    }

    @Test
    fun birdsCannotBeTappedWhileTheAnswerIsShowing() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val challenge = vm.state.value.challenge!!
        vm.onListen(challenge.letter); vm.onCheck()
        speaker.spokenTexts.clear()

        vm.onListen(challenge.options.first { !challenge.isCorrect(it.key) }.key)

        assertTrue(speaker.spokenTexts.isEmpty())
    }
}
