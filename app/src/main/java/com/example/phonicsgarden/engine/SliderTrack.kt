package com.example.phonicsgarden.engine

/**
 * The invisible ruler behind the blending slider. The track is split into segments (one per word
 * of a story, or one per sound tile of a flashcard); a segment's share of the track follows its
 * weight. Pure Kotlin, so it is unit tested.
 */
class SliderTrack(weights: List<Float>) {

    private val ends: List<Float>
    private val starts: List<Float>

    init {
        val safe = weights.map { it.coerceAtLeast(MIN_WEIGHT) }
        val total = safe.sum()
        var running = 0f
        val s = mutableListOf<Float>()
        val e = mutableListOf<Float>()
        safe.forEach { w ->
            s += running / total
            running += w
            e += running / total
        }
        starts = s
        ends = e
    }

    val size: Int get() = ends.size

    /** Which segment lies under [fraction] (0 = far left, 1 = far right). -1 for an empty track. */
    fun indexAt(fraction: Float): Int {
        if (ends.isEmpty()) return -1
        val f = fraction.coerceIn(0f, 1f)
        val index = ends.indexOfFirst { f < it }
        return if (index == -1) ends.lastIndex else index
    }

    /** The middle of a segment, for moving the thumb there. */
    fun centerOf(index: Int): Float {
        val i = index.coerceIn(0, (size - 1).coerceAtLeast(0))
        return if (ends.isEmpty()) 0f else (starts[i] + ends[i]) / 2f
    }

    private companion object {
        const val MIN_WEIGHT = 0.01f
    }
}

/** One word of a story, with where it sits. */
data class StoryWord(val text: String, val sentence: Int, val indexInSentence: Int, val endsSentence: Boolean) {
    /** The word as it should be said: no punctuation. */
    val spoken: String get() = text.replace(Regex("[^a-zA-Z]"), "")
}

/** A story as one run of words, so the slider can move through the whole thing. */
object StoryText {

    fun words(sentences: List<String>): List<StoryWord> = sentences.flatMapIndexed { sentenceIndex, sentence ->
        val parts = ReadAlong.words(sentence)
        parts.mapIndexed { i, text -> StoryWord(text, sentenceIndex, i, endsSentence = i == parts.lastIndex) }
    }

    /** Longer words get more room on the slider, so the pace feels natural. */
    fun weightOf(word: StoryWord): Float = word.spoken.length.coerceAtLeast(2).toFloat()

    fun track(words: List<StoryWord>): SliderTrack = SliderTrack(words.map(::weightOf))
}
