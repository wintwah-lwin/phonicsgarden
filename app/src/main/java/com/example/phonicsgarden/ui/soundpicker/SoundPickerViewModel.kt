package com.example.phonicsgarden.ui.soundpicker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.data.repository.WordRepository
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.util.Speaker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SoundGroup(val group: SoundSelection.Group, val sounds: List<Grapheme>)

/** A shortcut that ticks one teaching set of sounds (phase 1 = s a t p i n, and so on). */
data class SoundPreset(val phase: Int, val letters: List<String>)

data class SoundPickerState(
    val groups: List<SoundGroup> = emptyList(),
    /** Letters currently ticked. */
    val selected: Set<String> = emptySet(),
    val loaded: Boolean = false
) {
    val totalCount: Int get() = groups.sumOf { it.sounds.size }
    val canStart: Boolean get() = selected.isNotEmpty()

    /** Quick picks, one per teaching phase, in the usual order for introducing sounds. */
    val presets: List<SoundPreset>
        get() = groups.flatMap { it.sounds }
            .groupBy { it.phase }
            .toSortedMap()
            .map { (phase, sounds) -> SoundPreset(phase, sounds.sortedBy { it.id }.map { it.letter }) }

    /**
     * What to hand to the game. Everything ticked means "no choice" (an empty string), so the
     * game keeps its normal behaviour of favouring the sounds the child knows least.
     */
    val startArgument: String
        get() = if (selected.size >= totalCount) "" else SoundSelection.encode(selected)
}

@HiltViewModel
class SoundPickerViewModel @Inject constructor(
    private val wordRepository: WordRepository,
    private val settingsRepository: SettingsRepository,
    private val speaker: Speaker
) : ViewModel() {

    private val _state = MutableStateFlow(SoundPickerState())
    val state: StateFlow<SoundPickerState> = _state.asStateFlow()

    private var soundEnabled = true

    init {
        viewModelScope.launch {
            wordRepository.seedIfEmpty()
            val settings = settingsRepository.settings.first()
            soundEnabled = settings.soundEnabled
            val graphemes = wordRepository.allGraphemes()
            val groups = SoundSelection.Group.entries.mapNotNull { group ->
                val sounds = graphemes.filter { SoundSelection.groupOf(it) == group }
                if (sounds.isEmpty()) null else SoundGroup(group, sounds)
            }
            _state.value = SoundPickerState(
                groups = groups,
                selected = graphemes.map { it.letter }.toSet(), // start with everything ticked
                loaded = true
            )
        }
    }

    /** Ticks or unticks one sound, and says it out loud so a child can hear what they chose. */
    fun toggle(grapheme: Grapheme) {
        _state.update {
            val next = if (grapheme.letter in it.selected) it.selected - grapheme.letter else it.selected + grapheme.letter
            it.copy(selected = next)
        }
        if (soundEnabled) speaker.speak(grapheme.spokenSound)
    }

    /** The "All" button: ticks the whole group, or unticks it if it was already fully ticked. */
    fun toggleGroup(group: SoundSelection.Group) {
        _state.update { state ->
            val letters = state.groups.firstOrNull { it.group == group }?.sounds.orEmpty().map { it.letter }
            val allOn = letters.all { it in state.selected }
            state.copy(selected = if (allOn) state.selected - letters.toSet() else state.selected + letters)
        }
    }

    /** Ticks exactly the sounds in one quick pick (for example the first six sounds). */
    fun selectPreset(preset: SoundPreset) {
        _state.update { it.copy(selected = preset.letters.toSet()) }
    }

    fun selectAll() {
        _state.update { s -> s.copy(selected = s.groups.flatMap { g -> g.sounds.map { it.letter } }.toSet()) }
    }

    fun clearAll() {
        _state.update { it.copy(selected = emptySet()) }
    }
}
