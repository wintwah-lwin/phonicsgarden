package com.example.phonicsgarden.ui.playtime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.repository.PlayTimeRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.engine.PlayLimit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Tells the navigation when today's play time has reached the limit the grown-up set. */
@HiltViewModel
class PlayLimitViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    playTimeRepository: PlayTimeRepository
) : ViewModel() {

    val limitReached: StateFlow<Boolean> = combine(
        settingsRepository.settings,
        playTimeRepository.observePlayedTodayMillis()
    ) { settings, played ->
        PlayLimit.isReached(played, settings.dailyLimitMinutes)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
}
