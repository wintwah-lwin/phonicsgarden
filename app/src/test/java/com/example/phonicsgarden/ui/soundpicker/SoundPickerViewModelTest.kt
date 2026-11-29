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
    private val allLetters = ('a'..'z').map { it.toString() }.toSet()

    private fun viewModel(sound: Boolean = true) = SoundPickerViewModel(
        FakeWordRepository(),
        FakeSettingsRepository(AppSettings(soundEnabled = sound)),
        speaker
    )

    @Test
    fun offersAll26Sounds_withEverythingTickedToStart() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.loaded)
        assertEquals(allLetters, state.selected)
        assertEquals(26, state.totalCount)
        assertEquals("", state.startArgument) // everything ticked = no restriction
    }

    @Test
    fun groups_splitVowelsAndConsonants() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        val groups = vm.state.value.groups.associate { it.group to it.sounds.map { s -> s.letter }.toSet() }
        assertEquals(setOf("a", "e", "i", "o", "u"), groups[SoundSelection.Group.VOWELS])
        assertEquals(allLetters - setOf("a", "e", "i", "o", "u"), groups[SoundSelection.Group.CONSONANTS])
    }

    @Test
    fun quickPicks_followTheTeachingOrder() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        val presets = vm.state.value.presets
        assertEquals(listOf(1, 2, 3, 4), presets.map { it.phase })
        assertEquals(listOf("s", "a", "t", "p", "i", "n"), presets.first().letters)
        assertEquals(26, presets.sumOf { it.letters.size })
    }

    @Test
    fun selectPreset_ticksOnlyThatSet() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.selectPreset(vm.state.value.presets.first())

        assertEquals(setOf("s", "a", "t", "p", "i", "n"), vm.state.value.selected)
        assertEquals("a,i,n,p,s,t", vm.state.value.startArgument)
    }

    @Test
    fun toggle_removesAndAddsASound_andSpeaksIt() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val s = vm.state.value.groups.flatMap { it.sounds }.first { it.letter == "s" }

        vm.toggle(s)
        assertFalse("s" in vm.state.value.selected)
        assertFalse("s" in vm.state.value.startArgument.split(","))
        assertEquals(25, vm.state.value.selected.size)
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
        assertEquals(allLetters - setOf("a", "e", "i", "o", "u"), vm.state.value.selected)

        vm.toggleGroup(SoundSelection.Group.VOWELS)
        assertEquals(26, vm.state.value.selected.size)
    }

    @Test
    fun toggleGroup_onAPartlyTickedGroup_ticksEveryLetterInIt() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.clearAll()
        vm.toggle(vm.state.value.groups.flatMap { it.sounds }.first { it.letter == "a" })

        vm.toggleGroup(SoundSelection.Group.VOWELS)

        assertEquals(setOf("a", "e", "i", "o", "u"), vm.state.value.selected)
    }

    @Test
    fun clearAll_disablesStart_andSelectAllRestores() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.clearAll()
        assertFalse(vm.state.value.canStart)

        vm.selectAll()
        assertTrue(vm.state.value.canStart)
        assertEquals(26, vm.state.value.selected.size)
    }

    @Test
    fun offersThreeModes_andStartsInLetters() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(SoundSelection.Mode.LETTERS, vm.state.value.mode)
        assertEquals(SoundSelection.Mode.entries.toList(), vm.state.value.modes)
    }

    @Test
    fun selectMode_showsThatModesSounds_withAllTicked() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.selectMode(SoundSelection.Mode.DIGRAPHS)

        val shown = vm.state.value.groups.flatMap { it.sounds }.map { it.letter }.toSet()
        assertEquals(setOf("sh", "ch", "th", "wh", "ng", "oi", "oo", "ou"), shown)
        assertEquals(shown, vm.state.value.selected)
        assertEquals(
            setOf(SoundSelection.Group.CONSONANT_DIGRAPHS, SoundSelection.Group.VOWEL_DIGRAPHS),
            vm.state.value.groups.map { it.group }.toSet()
        )
    }

    @Test
    fun longVowelMode_listsTheFiveMacronVowels() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.selectMode(SoundSelection.Mode.LONG_VOWELS)

        assertEquals(
            setOf("ā", "ē", "ī", "ō", "ū"),
            vm.state.value.groups.flatMap { it.sounds }.map { it.letter }.toSet()
        )
    }

    @Test
    fun startArgument_outsideLetters_isAlwaysExplicit() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.selectMode(SoundSelection.Mode.DIGRAPHS)

        assertTrue(vm.state.value.startArgument.isNotEmpty())
        assertTrue("sh" in vm.state.value.startArgument.split(","))
    }

    @Test
    fun switchingBackToLetters_restoresTheEverythingTickedDefault() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.selectMode(SoundSelection.Mode.LONG_VOWELS)
        vm.selectMode(SoundSelection.Mode.LETTERS)

        assertEquals(26, vm.state.value.selected.size)
        assertEquals("", vm.state.value.startArgument)
    }

    @Test
    fun endless_isOffByDefault_andCanBeToggled() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertFalse(vm.state.value.endless)

        vm.setEndless(true)
        assertTrue(vm.state.value.endless)

        vm.selectMode(SoundSelection.Mode.DIGRAPHS) // changing mode keeps the choice
        assertTrue(vm.state.value.endless)
    }
}
