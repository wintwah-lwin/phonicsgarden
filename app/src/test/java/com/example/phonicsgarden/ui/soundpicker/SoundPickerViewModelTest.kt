package com.example.phonicsgarden.ui.soundpicker

import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.testutil.FakeSettingsRepository
import com.example.phonicsgarden.testutil.FakeTtsSpeaker
import com.example.phonicsgarden.testutil.FakeWordRepository
import com.example.phonicsgarden.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SoundPickerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val speaker = FakeTtsSpeaker()

    private fun viewModel(phase: Int = 1, sound: Boolean = true) = SoundPickerViewModel(
        FakeWordRepository(),
        FakeSettingsRepository(AppSettings(phase = phase, soundEnabled = sound)),
        speaker
    )

    @Test
    fun startsWithEveryUnlockedSoundTicked_andOnlyUnlockedOnesShown() = runTest {
        val vm = viewModel(phase = 1)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.loaded)
        assertEquals(setOf("s", "a", "t", "p", "i", "n"), state.selected)
        assertEquals(6, state.totalCount)
        assertEquals("", state.startArgument) // everything ticked = no restriction
    }

    @Test
    fun groups_splitVowelsAndConsonants() = runTest {
        val vm = viewModel(phase = 1)
        advanceUntilIdle()

        val groups = vm.state.value.groups.associate { it.group to it.sounds.map { s -> s.letter }.toSet() }
        assertEquals(setOf("a", "i"), groups[SoundSelection.Group.VOWELS])
        assertEquals(setOf("s", "t", "p", "n"), groups[SoundSelection.Group.CONSONANTS])
    }

    @Test
    fun toggle_removesAndAddsASound_andSpeaksIt() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val s = vm.state.value.groups.flatMap { it.sounds }.first { it.letter == "s" }

        vm.toggle(s)
        assertFalse("s" in vm.state.value.selected)
        assertEquals("a,i,n,p,t", vm.state.value.startArgument)
        assertEquals(listOf(s.spokenSound), speaker.spokenTexts)

        vm.toggle(s)
        assertTrue("s" in vm.state.value.selected)
    }

    @Test
    fun toggle_isSilentWhenSoundIsOff() = runTest {
        val vm = viewModel(sound = false)
        advanceUntilIdle()

        vm.toggle(vm.state.value.groups.first().sounds.first())

        assertTrue(speaker.spokenTexts.isEmpty())
    }

    @Test
    fun toggleGroup_unticksAFullyTickedGroup_thenTicksItAgain() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.toggleGroup(SoundSelection.Group.VOWELS)
        assertEquals(setOf("s", "t", "p", "n"), vm.state.value.selected)

        vm.toggleGroup(SoundSelection.Group.VOWELS)
        assertEquals(6, vm.state.value.selected.size)
    }

    @Test
    fun toggleGroup_onAPartlyTickedGroup_ticksEveryLetterInIt() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.clearAll()
        vm.toggle(vm.state.value.groups.flatMap { it.sounds }.first { it.letter == "a" })

        vm.toggleGroup(SoundSelection.Group.VOWELS)

        assertEquals(setOf("a", "i"), vm.state.value.selected)
    }

    @Test
    fun clearAll_disablesStart_andSelectAllRestores() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.clearAll()
        assertFalse(vm.state.value.canStart)

        vm.selectAll()
        assertTrue(vm.state.value.canStart)
        assertEquals(6, vm.state.value.selected.size)
    }
}
