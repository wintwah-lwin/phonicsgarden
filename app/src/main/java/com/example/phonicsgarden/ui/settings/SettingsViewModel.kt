package com.example.phonicsgarden.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.data.repository.ContentRepository
import com.example.phonicsgarden.data.repository.ContentSyncResult
import com.example.phonicsgarden.data.repository.DownloadedContentCounts
import com.example.phonicsgarden.data.repository.PlayTimeRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.data.repository.WordPackSyncResult
import com.example.phonicsgarden.data.repository.WordRepository
import com.example.phonicsgarden.engine.PlayLimit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What happened the last time the parent asked to check for new words. */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Checking : SyncStatus
    data class Updated(val added: Int) : SyncStatus
    data object UpToDate : SyncStatus
    data object Offline : SyncStatus
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val wordRepository: WordRepository,
    playTimeRepository: PlayTimeRepository,
    private val contentRepository: ContentRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val downloadedWords: StateFlow<Int> = wordRepository.observeDownloadedWordCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** How many extra stories and flashcard words are stored from the online content. */
    val downloadedContent: StateFlow<DownloadedContentCounts> = contentRepository.observeDownloadedCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DownloadedContentCounts())

    /** Minutes played today, shown to the grown-up next to the daily limit. */
    val playedTodayMinutes: StateFlow<Int> = playTimeRepository.observePlayedTodayMillis()
        .map { PlayLimit.minutesPlayed(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { repository.setSoundEnabled(enabled) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { repository.setReducedMotion(enabled) }
    fun setDailyLimitMinutes(minutes: Int) = viewModelScope.launch { repository.setDailyLimitMinutes(minutes) }
    fun setDarkModeEnabled(enabled: Boolean) = viewModelScope.launch { repository.setDarkModeEnabled(enabled) }
    fun setWordFamiliesEnabled(enabled: Boolean) = viewModelScope.launch { repository.setWordFamiliesEnabled(enabled) }

    /** Downloads the latest words, stories and flashcards (only when the parent asks, plus once at app start). */
    fun checkForNewWords() {
        if (_syncStatus.value == SyncStatus.Checking) return
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.Checking
            val words = wordRepository.syncWordPack()
            val content = contentRepository.sync()
            _syncStatus.value = if (words is WordPackSyncResult.Failed && content is ContentSyncResult.Failed) {
                SyncStatus.Offline // nothing could be reached; what is stored still works
            } else {
                val added = (words as? WordPackSyncResult.Success)?.added.orZero() +
                    (content as? ContentSyncResult.Success)?.let { it.storiesAdded + it.flashcardsAdded }.orZero()
                if (added > 0) SyncStatus.Updated(added) else SyncStatus.UpToDate
            }
        }
    }
}

private fun Int?.orZero(): Int = this ?: 0
