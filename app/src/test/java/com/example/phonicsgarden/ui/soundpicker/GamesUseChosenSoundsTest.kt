package com.example.phonicsgarden.ui.soundpicker

import androidx.lifecycle.SavedStateHandle
import com.example.phonicsgarden.engine.ChallengeGenerator
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.engine.WordChallengeGenerator
import com.example.phonicsgarden.testutil.FakeProgressRepository
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.FakeSoundEffects
import com.example.phonicsgarden.testutil.FakeTtsSpeaker
import com.example.phonicsgarden.testutil.FakeWordRepository
import com.example.phonicsgarden.testutil.MainDispatcherRule
import com.example.phonicsgarden.ui.games.bubble.BubblePopViewModel
import com.example.phonicsgarden.ui.games.monster.FeedMonsterViewModel
import com.example.phonicsgarden.ui.games.tracing.TracingViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The picker hands the chosen sounds to each game through the navigation argument. */
@OptIn(ExperimentalCoroutinesApi::class)
class GamesUseChosenSoundsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val words = FakeWordRepository()
    private val progress = FakeProgressRepository()
    private val settings = FakeSettingsRepository()
    private fun handle(letters: String) = SavedStateHandle(mapOf(SoundSelection.ARG_LETTERS to letters))

    @Test
    fun bubblePop_onlyAsksAboutChosenSounds_andOffersChosenOptions() = runTest {
        val vm = BubblePopViewModel(
            words, progress, settings, ChallengeGenerator(), FakeTtsSpeaker(), FakeSoundEffects(),
            handle("a,e,i,o,u")
        )
        advanceUntilIdle()

        // Every question in the round has to be about a vowel, answers included.
        repeat(BubblePopViewModel.ROUND_LENGTH) {
            val challenge = vm.state.value.challenge!!
            assertTrue(challenge.correctAnswer in setOf("a", "e", "i", "o", "u"))
            assertTrue(challenge.options.all { it in setOf("a", "e", "i", "o", "u") })
            vm.onAnswer(challenge.correctAnswer)
            advanceUntilIdle()
        }
        assertTrue(vm.state.value.finished)
    }

    @Test
    fun bubblePop_withOneChosenSound_stillPlaysAFullRoundOfThatSound() = runTest {
        val vm = BubblePopViewModel(
            words, progress, settings, ChallengeGenerator(), FakeTtsSpeaker(), FakeSoundEffects(),
            handle("s")
        )
        advanceUntilIdle()

        assertEquals(BubblePopViewModel.ROUND_LENGTH, vm.state.value.total)
        assertEquals("s", vm.state.value.challenge!!.correctAnswer)
        assertEquals(4, vm.state.value.challenge!!.options.size) // topped up from unlocked sounds
    }

    @Test
    fun bubblePop_withNoChoice_usesEverySound() = runTest {
        val vm = BubblePopViewModel(
            words, progress, settings, ChallengeGenerator(), FakeTtsSpeaker(), FakeSoundEffects()
        )
        advanceUntilIdle()

        assertEquals(BubblePopViewModel.ROUND_LENGTH, vm.state.value.total)
    }

    @Test
    fun feedMonster_onlyAsksAboutChosenSounds() = runTest {
        val speaker = FakeTtsSpeaker()
        val vm = FeedMonsterViewModel(
            words, progress, settings, WordChallengeGenerator(), speaker, FakeSoundEffects(),
            handle("s,m,b")
        )
        advanceUntilIdle()

        val chosenSpoken = setOf("sss", "mmm", "buh")
        val prompt = vm.state.value.challenge!!.prompt
        assertTrue(chosenSpoken.any { prompt.endsWith(it) })
        assertEquals(FeedMonsterViewModel.ROUND_LENGTH, vm.state.value.total)
    }

    @Test
    fun tracing_onlyPracticesChosenLetters() = runTest {
        val vm = TracingViewModel(
            words, progress, settings, FakeTtsSpeaker(), FakeSoundEffects(), handle("o,c")
        )
        advanceUntilIdle()

        assertTrue(vm.state.value.letter in setOf("o", "c"))
        assertEquals(TracingViewModel.ROUND_LENGTH, vm.state.value.total)
    }

    private fun endlessHandle(letters: String) = SavedStateHandle(
        mapOf(SoundSelection.ARG_LETTERS to letters, SoundSelection.ARG_ENDLESS to true)
    )

    @Test
    fun bubblePop_inDigraphMode_onlyAsksAboutDigraphs() = runTest {
        val digraphs = setOf("sh", "ch", "th", "wh", "ng", "oi", "oo", "ou")
        val vm = BubblePopViewModel(
            words, progress, settings, ChallengeGenerator(), FakeTtsSpeaker(), FakeSoundEffects(),
            handle("sh,ch")
        )
        advanceUntilIdle()

        repeat(BubblePopViewModel.ROUND_LENGTH) {
            val challenge = vm.state.value.challenge!!
            assertTrue(challenge.correctAnswer in digraphs)
            assertTrue(challenge.options.all { it in digraphs })
            vm.onAnswer(challenge.correctAnswer)
            advanceUntilIdle()
        }
        assertTrue(vm.state.value.finished)
    }

    @Test
    fun bubblePop_inLongVowelMode_onlyAsksAboutLongVowels() = runTest {
        val longVowels = setOf("ā", "ē", "ī", "ō", "ū")
        val vm = BubblePopViewModel(
            words, progress, settings, ChallengeGenerator(), FakeTtsSpeaker(), FakeSoundEffects(),
            handle("ā,ē")
        )
        advanceUntilIdle()

        val challenge = vm.state.value.challenge!!
        assertTrue(challenge.correctAnswer in longVowels)
        assertTrue(challenge.options.all { it in longVowels })
    }

    @Test
    fun bubblePop_endless_neverFinishes_andHasNoScore() = runTest {
        val vm = BubblePopViewModel(
            words, progress, settings, ChallengeGenerator(), FakeTtsSpeaker(), FakeSoundEffects(),
            endlessHandle("a,e")
        )
        advanceUntilIdle()
        assertTrue(vm.state.value.endless)

        repeat(BubblePopViewModel.ROUND_LENGTH * 3) {
            val challenge = vm.state.value.challenge!!
            vm.onAnswer(challenge.correctAnswer)
            advanceUntilIdle()
        }

        assertTrue(!vm.state.value.finished)
        assertEquals(0, vm.state.value.total)
        assertTrue(vm.state.value.challenge != null)
    }

    @Test
    fun feedMonster_endless_neverFinishes() = runTest {
        val vm = FeedMonsterViewModel(
            words, progress, settings, WordChallengeGenerator(), FakeTtsSpeaker(), FakeSoundEffects(),
            endlessHandle("s,m,b")
        )
        advanceUntilIdle()
        assertTrue(vm.state.value.endless)

        repeat(FeedMonsterViewModel.ROUND_LENGTH * 2) {
            val challenge = vm.state.value.challenge!!
            vm.onFed(challenge.correctWords.first())
            advanceUntilIdle()
        }

        assertTrue(!vm.state.value.finished)
    }

    @Test
    fun tracing_endless_neverFinishes() = runTest {
        val vm = TracingViewModel(
            words, progress, settings, FakeTtsSpeaker(), FakeSoundEffects(), endlessHandle("o,c")
        )
        advanceUntilIdle()
        assertTrue(vm.state.value.endless)
        assertTrue(!vm.state.value.finished)
    }
}
