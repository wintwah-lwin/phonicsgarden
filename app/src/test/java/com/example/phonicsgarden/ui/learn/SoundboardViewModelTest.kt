package com.example.phonicsgarden.ui.learn

import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.FakeActivityRepository
import com.example.phonicsgarden.testutil.FakeTtsSpeaker
import com.example.phonicsgarden.testutil.MainDispatcherRule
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
class SoundboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val speaker = FakeTtsSpeaker()
    private val activity = FakeActivityRepository()

    private fun viewModel(sound: Boolean = true) =
        SoundboardViewModel(FakeSettingsRepository(AppSettings(soundEnabled = sound)), speaker, activity)

    @Test
    fun hasEverySoundFromTheStart() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(39, vm.state.value.sections.sumOf { it.sounds.size })
    }

    @Test
    fun tappingAKey_saysItsSound_andLightsItUpBriefly() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val sh = SeedData.graphemes.first { it.letter == "sh" }

        vm.onTap(sh)

        assertEquals(listOf(sh.spokenSound), speaker.spokenTexts)
        assertEquals("sh", vm.state.value.active)
        advanceUntilIdle()
        assertNull(vm.state.value.active)
    }

    @Test
    fun tappingManyKeysQuickly_playsEachOne() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        SeedData.graphemes.take(5).forEach { vm.onTap(it) }

        assertEquals(SeedData.graphemes.take(5).map { it.spokenSound }, speaker.spokenTexts)
        assertEquals(SeedData.graphemes[4].letter, vm.state.value.active)
    }

    @Test
    fun whenSoundIsOffInSettings_keysStayQuiet_andTheBoardSaysWhy() = runTest {
        val vm = viewModel(sound = false)
        advanceUntilIdle()

        vm.onTap(SeedData.graphemes.first())

        assertTrue(speaker.spokenTexts.isEmpty())
        assertFalse(vm.state.value.soundEnabled)
    }

    @Test
    fun everyTap_isCountedAsOneSoundHeard() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val sounds = vm.state.value.sections.flatMap { it.sounds }

        vm.onTap(sounds[0])
        vm.onTap(sounds[1])
        advanceUntilIdle()

        assertEquals(
            List(2) { listOf<Any>(SoundboardViewModel.GAME_NAME, 0, 0, 1) },
            activity.recorded
        )
    }

    @Test
    fun aTapIsCounted_evenWhenSoundIsOff() = runTest {
        val vm = viewModel(sound = false)
        advanceUntilIdle()

        vm.onTap(vm.state.value.sections.first().sounds.first())
        advanceUntilIdle()

        assertEquals(1, activity.recorded.size)
    }
}
