package com.example.phonicsgarden.ui.games.flashcards

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.repository.ActivityRepository
import com.example.phonicsgarden.data.repository.ContentRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.data.repository.WordFamilyRepository
import com.example.phonicsgarden.data.repository.WordFamilyResult
import com.example.phonicsgarden.engine.FlashcardWord
import com.example.phonicsgarden.engine.FlashcardLevel
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.engine.SliderTrack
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

const val ARG_LEVELS = "levels"

/** What the "words in this family" strip under a card is doing. */
enum class FamilyStatus { HIDDEN, LOADING, READY, NONE, OFFLINE }

data class FlashcardsState(
    val word: FlashcardWord? = null,
    /** 1 for the first card, counting up for as long as the child keeps going. */
    val cardNumber: Int = 0,
    val canGoBack: Boolean = false,
    /** The sound tile that is playing right now, or -1. */
    val activeUnit: Int = -1,
    /** True while the whole word is being said. */
    val wordPlaying: Boolean = false,
    /** Where the blending slider handle is, from 0 (left) to 1 (right). */
    val sliderFraction: Float = 0f,
    /** The tile under the handle, or -1 before the handle has been used on this card. */
    val slideIndex: Int = -1,
    val reducedMotion: Boolean = false,
    /** Hidden unless a grown-up turned on Word families in Settings. */
    val familyStatus: FamilyStatus = FamilyStatus.HIDDEN,
    /** Words that end the same way as the card, when [familyStatus] is READY. */
    val familyWords: List<String> = emptyList()
)

/**
 * Word flashcards: random words from the chosen levels, one after another with no end. Tapping a
 * tile says that sound, the play button says the whole word. Nothing is scored, so there is
 * nothing to get wrong.
 */
@HiltViewModel
class FlashcardsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val speaker: Speaker,
    private val activityRepository: ActivityRepository,
    private val contentRepository: ContentRepository,
    private val wordFamilyRepository: WordFamilyRepository,
    savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val levels: Set<FlashcardLevel> = FlashcardWords.decode(savedStateHandle.get<String>(ARG_LEVELS))

    /** The words to draw from: built-in plus downloaded, for the chosen levels. Filled in when the cards start. */
    private var pool: List<FlashcardWord> = emptyList()

    private val _state = MutableStateFlow(FlashcardsState())
    val state: StateFlow<FlashcardsState> = _state.asStateFlow()

    private val queue = ArrayDeque<FlashcardWord>()
    private val history = mutableListOf<FlashcardWord>()
    private var position = -1
    /** Cards that dropped out of the history, so the card counter keeps counting up. */
    private var scrolledOut = 0
    private var soundEnabled = true
    private var familiesEnabled = false
    private var tileJob: Job? = null
    private var familyJob: Job? = null

    /** One equal stretch of slider for each sound tile of the card on screen. */
    private var track = SliderTrack(emptyList())

    /** Tiles the handle has gone over since it was last at the start; all of them means the word is blended. */
    private val visited = mutableSetOf<Int>()
    private var blendJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            soundEnabled = settings.soundEnabled
            familiesEnabled = settings.wordFamiliesEnabled
            _state.update { it.copy(reducedMotion = settings.reducedMotion) }
            // If the chosen levels somehow match nothing, fall back to every built-in word rather than showing nothing.
            pool = FlashcardWords.forLevels(levels, contentRepository.observeFlashcardWords().first())
                .ifEmpty { FlashcardWords.all }
            next()
        }
    }

    /** A random word that was not the one just shown; the whole pool comes round before any repeat. */
    private fun drawWord(): FlashcardWord {
        if (queue.isEmpty()) {
            val fresh = pool.shuffled().toMutableList()
            val last = history.lastOrNull()
            if (fresh.size > 1 && fresh.first() == last) fresh.add(fresh.removeAt(0))
            queue.addAll(fresh)
        }
        return queue.removeFirst()
    }

    fun next() {
        position++
        if (position >= history.size) {
            history.add(drawWord())
            if (history.size > MAX_HISTORY) {
                history.removeAt(0)
                position--
                scrolledOut++
            }
        }
        showCurrent()
    }

    fun previous() {
        if (position <= 0) return
        position--
        showCurrent()
    }

    private fun showCurrent() {
        tileJob?.cancel()
        blendJob?.cancel()
        track = SliderTrack(List(history[position].soundCount) { 1f })
        visited.clear()
        _state.update {
            it.copy(
                sliderFraction = 0f,
                slideIndex = -1,
                word = history[position],
                cardNumber = scrolledOut + position + 1,
                canGoBack = position > 0,
                activeUnit = -1,
                wordPlaying = false
            )
        }
        loadFamily(history[position])
    }

    /** Asks for words that end like [word], if a grown-up turned that on. The card works the same without it. */
    private fun loadFamily(word: FlashcardWord) {
        familyJob?.cancel()
        if (!familiesEnabled) return
        _state.update { it.copy(familyStatus = FamilyStatus.LOADING, familyWords = emptyList()) }
        familyJob = viewModelScope.launch {
            val result = wordFamilyRepository.familyOf(word.text)
            if (_state.value.word != word) return@launch // the child already moved on
            _state.update {
                when (result) {
                    is WordFamilyResult.Found -> it.copy(familyStatus = FamilyStatus.READY, familyWords = result.words)
                    WordFamilyResult.NoneFound -> it.copy(familyStatus = FamilyStatus.NONE, familyWords = emptyList())
                    WordFamilyResult.Unavailable -> it.copy(familyStatus = FamilyStatus.OFFLINE, familyWords = emptyList())
                }
            }
        }
    }

    /** Says a word from the family strip. */
    fun onTapFamilyWord(text: String) {
        if (soundEnabled) speaker.speak(text)
        countExplored()
    }

    /** Says the sound on one tile. */
    fun onTapSound(index: Int) {
        val unit = _state.value.word?.units?.getOrNull(index) ?: return
        if (soundEnabled) speaker.speak(unit.spoken)
        countExplored()
        tileJob?.cancel()
        _state.update { it.copy(activeUnit = index, wordPlaying = false) }
        tileJob = viewModelScope.launch {
            delay(TILE_MS)
            _state.update { if (it.activeUnit == index) it.copy(activeUnit = -1) else it }
        }
    }

    /**
     * The child drags the slider handle along the word. Each tile it reaches says its sound, so
     * sliding steadily blends h... o... p... When the handle is let go at the end after passing
     * every tile, the whole word is said.
     */
    fun onSlide(fraction: Float) {
        val f = fraction.coerceIn(0f, 1f)
        val index = track.indexAt(f)
        if (index < 0) return
        slideTo(index, f)
    }

    /** The back and forward buttons: one tile at a time, for anyone who cannot drag. */
    fun onStep(delta: Int) {
        val count = _state.value.word?.soundCount ?: return
        val index = (_state.value.slideIndex + delta).coerceIn(0, count - 1)
        slideTo(index, track.centerOf(index))
        onSlideFinished()
    }

    /** The handle was let go. At the end of a full slide, the blended word is said. */
    fun onSlideFinished() {
        val state = _state.value
        val word = state.word ?: return
        if (state.slideIndex == word.soundCount - 1 && visited.size == word.soundCount) {
            visited.clear()
            blendJob?.cancel()
            // A short pause after the last sound, then the sounds come together as the word.
            blendJob = viewModelScope.launch {
                delay(BLEND_PAUSE_MS)
                if (_state.value.word == word) playWord()
            }
        }
    }

    private fun slideTo(index: Int, fraction: Float) {
        blendJob?.cancel()
        val previous = _state.value.slideIndex
        val restarting = index == 0 && previous > 0 // back at the start: begin again
        if (restarting) visited.clear()
        if (restarting || previous < 0) {
            visited.add(index)
        } else {
            // A fast finger can skip a tile between two touch events, so count the ones in between.
            for (i in minOf(index, previous)..maxOf(index, previous)) visited.add(i)
        }

        _state.update { it.copy(sliderFraction = fraction, slideIndex = index, wordPlaying = false) }
        if (index != previous) {
            val unit = _state.value.word?.units?.getOrNull(index) ?: return
            if (soundEnabled) speaker.speak(unit.spoken)
            countExplored()
        }
    }

    /** One more sound or word listened to, for the day's history. Nothing is scored. */
    private fun countExplored() {
        viewModelScope.launch { activityRepository.record(GAME_NAME, explored = 1) }
    }

    /** Says the whole word. */
    fun playWord() {
        val word = _state.value.word ?: return
        if (soundEnabled) speaker.speak(word.text)
        countExplored()
        tileJob?.cancel()
        _state.update { it.copy(activeUnit = -1, wordPlaying = true) }
        tileJob = viewModelScope.launch {
            delay(WORD_MS)
            _state.update { it.copy(wordPlaying = false) }
        }
    }

    override fun onCleared() {
        speaker.stop()
        super.onCleared()
    }

    companion object {
        const val GAME_NAME = "flashcards"
        private const val TILE_MS = 700L
        private const val WORD_MS = 1200L
        const val BLEND_PAUSE_MS = 500L
        private const val MAX_HISTORY = 50
    }
}
