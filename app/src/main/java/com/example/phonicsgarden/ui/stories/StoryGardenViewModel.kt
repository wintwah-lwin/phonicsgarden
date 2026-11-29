package com.example.phonicsgarden.ui.stories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.local.PhonicsStory
import com.example.phonicsgarden.data.local.SeedStories
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.engine.ReadAlong
import com.example.phonicsgarden.util.Speaker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Which word of which sentence, so a repeated word ("sat", "a") only lights up where it was tapped. */
data class WordPosition(val sentence: Int, val word: Int)

data class StoryGardenState(
    /** Stories the grown-up has unlocked (by the phase in Settings). */
    val stories: List<PhonicsStory> = SeedStories.stories.filter { it.phase <= 1 },
    val selectedStory: PhonicsStory = SeedStories.stories.first(),
    val highlight: WordPosition? = null,
    /** The sentence currently being read aloud, if any. */
    val readingSentence: Int? = null,
    /** True while "Read me the story" is playing. */
    val readingAll: Boolean = false,
    /** How many stories are still locked, so the screen can say more will come. */
    val lockedCount: Int = 0,
    val soundEnabled: Boolean = true
) {
    val isReading: Boolean get() = readingSentence != null || readingAll
}

@HiltViewModel
class StoryGardenViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val speaker: Speaker
) : ViewModel() {

    private val _state = MutableStateFlow(StoryGardenState())
    val state: StateFlow<StoryGardenState> = _state.asStateFlow()

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val unlocked = SeedStories.stories.filter { it.phase <= settings.phase }
                .ifEmpty { listOf(SeedStories.stories.first()) }
            _state.update {
                it.copy(
                    stories = unlocked,
                    selectedStory = unlocked.first(),
                    lockedCount = SeedStories.stories.size - unlocked.size,
                    soundEnabled = settings.soundEnabled
                )
            }
        }
    }

    fun selectStory(story: PhonicsStory) {
        stopReading()
        _state.update { it.copy(selectedStory = story) }
    }

    /** Tapping a word says just that word and lights it up briefly. */
    fun onWordTapped(position: WordPosition, rawWord: String) {
        val cleanWord = rawWord.replace(Regex("[^a-zA-Z]"), "")
        if (cleanWord.isEmpty()) return

        stopReading()
        _state.update { it.copy(highlight = position) }
        speak(cleanWord)

        activeJob = viewModelScope.launch {
            delay(TAP_HIGHLIGHT_MS)
            _state.update { if (it.highlight == position) it.copy(highlight = null) else it }
        }
    }

    /** Reads one sentence aloud, lighting up each word as it goes. */
    fun readSentence(index: Int) {
        stopReading()
        activeJob = viewModelScope.launch {
            readAloud(index)
            _state.update { it.copy(readingSentence = null) }
        }
    }

    /** Reads the whole story, sentence by sentence. */
    fun readStory() {
        stopReading()
        val sentenceCount = _state.value.selectedStory.sentences.size
        _state.update { it.copy(readingAll = true) }
        activeJob = viewModelScope.launch {
            for (index in 0 until sentenceCount) {
                readAloud(index)
                delay(SENTENCE_PAUSE_MS)
            }
            _state.update { it.copy(readingSentence = null, readingAll = false) }
        }
    }

    fun stopReading() {
        activeJob?.cancel()
        activeJob = null
        speaker.stop()
        _state.update { it.copy(highlight = null, readingSentence = null, readingAll = false) }
    }

    override fun onCleared() {
        speaker.stop() // do not keep talking after the child leaves the page
    }

    private suspend fun readAloud(index: Int) {
        val sentence = _state.value.selectedStory.sentences.getOrNull(index) ?: return
        _state.update { it.copy(readingSentence = index) }
        speak(sentence)
        ReadAlong.durations(sentence).forEachIndexed { wordIndex, duration ->
            _state.update { it.copy(highlight = WordPosition(index, wordIndex)) }
            delay(duration)
        }
        _state.update { it.copy(highlight = null) }
    }

    private fun speak(text: String) {
        if (_state.value.soundEnabled) speaker.speak(text)
    }

    companion object {
        const val TAP_HIGHLIGHT_MS = 1200L
        const val SENTENCE_PAUSE_MS = 600L
    }
}
