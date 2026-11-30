package com.example.phonicsgarden.ui.stories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.local.PhonicsStory
import com.example.phonicsgarden.data.local.SeedStories
import com.example.phonicsgarden.data.repository.ContentRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.engine.ReadAlong
import com.example.phonicsgarden.engine.SliderTrack
import com.example.phonicsgarden.engine.StoryText
import com.example.phonicsgarden.engine.StoryWord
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

data class StoryGardenState(
    val stories: List<PhonicsStory> = SeedStories.stories,
    val selectedStory: PhonicsStory = SeedStories.stories.first(),
    /** Where the slider handle is: 0 (start of the story) to 1 (the end). */
    val fraction: Float = 0f,
    /** The word under the handle, counting every word of the story from 0. */
    val current: Int = 0,
    /** True while "Read to me" is playing; the handle moves along by itself. */
    val readingAll: Boolean = false,
    val soundEnabled: Boolean = true,
    /** When on, each word is said as the handle reaches it. */
    val speakWhileSliding: Boolean = false,
    val reducedMotion: Boolean = false
) {
    val isReading: Boolean get() = readingAll
}

/**
 * The story page. The whole story is one run of words with a slider underneath: the child slides
 * the handle along while reading aloud, words they have passed turn orange, and the word under the
 * handle is lit. Tapping a word says it; "Read to me" reads the story and moves the handle itself.
 */
@HiltViewModel
class StoryGardenViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val speaker: Speaker,
    private val contentRepository: ContentRepository
) : ViewModel() {

    private val _state = MutableStateFlow(StoryGardenState())
    val state: StateFlow<StoryGardenState> = _state.asStateFlow()

    private var words: List<StoryWord> = StoryText.words(SeedStories.stories.first().sentences)
    private var track: SliderTrack = StoryText.track(words)
    private var readingJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            _state.update { it.copy(soundEnabled = settings.soundEnabled, reducedMotion = settings.reducedMotion) }
        }
        // Built-in stories plus any downloaded ones; the story being read stays selected when the list changes.
        viewModelScope.launch {
            contentRepository.observeStories().collect { stories ->
                _state.update { it.copy(stories = stories) }
            }
        }
    }

    fun selectStory(story: PhonicsStory) {
        stopReading()
        words = StoryText.words(story.sentences)
        track = StoryText.track(words)
        _state.update { it.copy(selectedStory = story, fraction = 0f, current = 0) }
    }

    /** The child drags the handle. Reading by the app stops, because the child is in charge now. */
    fun onSlide(fraction: Float) {
        if (_state.value.readingAll) stopReading()
        val f = fraction.coerceIn(0f, 1f)
        val index = track.indexAt(f)
        val changed = index != _state.value.current
        _state.update { it.copy(fraction = f, current = index) }
        if (changed && _state.value.speakWhileSliding) speakWord(index)
    }

    /** The back and forward buttons: move one word at a time. */
    fun onStep(delta: Int) {
        if (_state.value.readingAll) stopReading()
        val index = (_state.value.current + delta).coerceIn(0, (words.size - 1).coerceAtLeast(0))
        moveTo(index)
        if (_state.value.speakWhileSliding) speakWord(index)
    }

    /** Tapping a word says it and moves the handle to it. */
    fun onWordTapped(index: Int) {
        if (index !in words.indices) return
        if (_state.value.readingAll) stopReading()
        moveTo(index)
        speakWord(index)
    }

    fun toggleSpeakWhileSliding() {
        _state.update { it.copy(speakWhileSliding = !it.speakWhileSliding) }
    }

    /** Back to the start of the story. */
    fun restart() {
        stopReading()
        _state.update { it.copy(fraction = 0f, current = 0) }
    }

    /** Reads the whole story aloud, sliding the handle along word by word. */
    fun readStory() {
        stopReading()
        _state.update { it.copy(readingAll = true) }
        readingJob = viewModelScope.launch {
            val sentences = _state.value.selectedStory.sentences
            sentences.forEachIndexed { sentenceIndex, sentence ->
                speak(sentence)
                val durations = ReadAlong.durations(sentence)
                words.withIndex().filter { it.value.sentence == sentenceIndex }.forEachIndexed { i, (wordIndex, _) ->
                    moveTo(wordIndex)
                    delay(durations.getOrElse(i) { ReadAlong.BASE_MS })
                }
                delay(SENTENCE_PAUSE_MS)
            }
            _state.update { it.copy(readingAll = false) }
        }
    }

    fun stopReading() {
        readingJob?.cancel()
        readingJob = null
        speaker.stop()
        _state.update { it.copy(readingAll = false) }
    }

    override fun onCleared() {
        speaker.stop() // do not keep talking after the child leaves the page
    }

    private fun moveTo(index: Int) {
        _state.update { it.copy(current = index, fraction = track.centerOf(index)) }
    }

    private fun speakWord(index: Int) {
        val spoken = words.getOrNull(index)?.spoken.orEmpty()
        if (spoken.isNotEmpty()) speak(spoken)
    }

    private fun speak(text: String) {
        if (_state.value.soundEnabled) speaker.speak(text)
    }

    companion object {
        const val SENTENCE_PAUSE_MS = 600L
    }
}
