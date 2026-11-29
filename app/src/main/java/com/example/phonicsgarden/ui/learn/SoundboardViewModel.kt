package com.example.phonicsgarden.ui.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.data.repository.ActivityRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.engine.Soundboard
import com.example.phonicsgarden.engine.SoundboardSection
import com.example.phonicsgarden.util.Speaker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SoundboardState(
    val sections: List<SoundboardSection> = emptyList(),
    /** The key that was tapped last (its letter), lit up for a moment. */
    val active: String? = null,
    /** False when the grown-up turned sound off in Settings, so the board can say why it is quiet. */
    val soundEnabled: Boolean = true,
    val reducedMotion: Boolean = false
)

/** The soundboard: tap a key, hear the sound. No score, no end, nothing to get wrong. */
@HiltViewModel
class SoundboardViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val speaker: Speaker,
    private val activityRepository: ActivityRepository
) : ViewModel() {

    // The sounds are built into the app, so the board never has to wait for the database.
    private val _state = MutableStateFlow(SoundboardState(sections = Soundboard.sections(SeedData.graphemes)))
    val state: StateFlow<SoundboardState> = _state.asStateFlow()

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _state.update { it.copy(soundEnabled = settings.soundEnabled, reducedMotion = settings.reducedMotion) }
            }
        }
    }

    fun onTap(sound: Grapheme) {
        if (_state.value.soundEnabled) speaker.speak(sound.spokenSound)
        viewModelScope.launch { activityRepository.record(GAME_NAME, explored = 1) }
        activeJob?.cancel()
        _state.update { it.copy(active = sound.letter) }
        activeJob = viewModelScope.launch {
            delay(LIGHT_MS)
            _state.update { if (it.active == sound.letter) it.copy(active = null) else it }
        }
    }

    companion object {
        const val GAME_NAME = "soundboard"
        private const val LIGHT_MS = 600L
    }
}
