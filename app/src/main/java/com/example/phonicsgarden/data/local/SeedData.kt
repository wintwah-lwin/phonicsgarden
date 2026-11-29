package com.example.phonicsgarden.data.local

import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.data.local.entity.Word

/**
 * Bundled starter content so the app works fully offline.
 * NOTE: spokenSound values are approximations for text-to-speech. Recorded audio clips
 * of real phoneme pronunciations would be more accurate (future improvement).
 */
object SeedData {
    /**
     * All 26 letters are available from the start. The "phase" is only the suggested teaching
     * order (the sound picker offers each phase as a quick pick); it never locks anything.
     */
    val graphemes = listOf(
        // Phase 1: s a t p i n
        Grapheme(1, "s", "sss", 1),
        Grapheme(2, "a", "ah", 1),
        Grapheme(3, "t", "tuh", 1),
        Grapheme(4, "p", "puh", 1),
        Grapheme(5, "i", "ih", 1),
        Grapheme(6, "n", "nnn", 1),
        // Phase 2: m d g o c k
        Grapheme(7, "m", "mmm", 2),
        Grapheme(8, "d", "duh", 2),
        Grapheme(9, "g", "guh", 2),
        Grapheme(10, "o", "aw", 2),
        Grapheme(11, "c", "kuh", 2),
        Grapheme(12, "k", "kuh", 2),
        // Phase 3: e u r h b f
        Grapheme(13, "e", "eh", 3),
        Grapheme(14, "u", "uh", 3),
        Grapheme(15, "r", "rrr", 3),
        Grapheme(16, "h", "huh", 3),
        Grapheme(17, "b", "buh", 3),
        Grapheme(18, "f", "fff", 3),
        // Phase 4: j l q v w x y z
        Grapheme(19, "j", "juh", 4),
        Grapheme(20, "l", "lll", 4),
        Grapheme(21, "q", "kwuh", 4),
        Grapheme(22, "v", "vvv", 4),
        Grapheme(23, "w", "wuh", 4),
        Grapheme(24, "x", "ks", 4),
        Grapheme(25, "y", "yuh", 4),
        Grapheme(26, "z", "zzz", 4),
        // Phase 5: digraphs (two letters, one sound): sh ch th wh ng oi oo ou
        Grapheme(27, "sh", "shh", 5),
        Grapheme(28, "ch", "chuh", 5),
        Grapheme(29, "th", "thh", 5),
        Grapheme(30, "wh", "whuh", 5),
        Grapheme(31, "ng", "ng", 5),
        Grapheme(32, "oi", "oy", 5),
        Grapheme(33, "oo", "oo", 5),
        Grapheme(34, "ou", "ow", 5),
        // Phase 6: long vowels (shown with a macron): ā ē ī ō ū
        Grapheme(35, "ā", "ay", 6),
        Grapheme(36, "ē", "ee", 6),
        Grapheme(37, "ī", "eye", 6),
        Grapheme(38, "ō", "oh", 6),
        Grapheme(39, "ū", "yoo", 6)
    )

    /**
     * Letters that have no picture word in Feed the Monster (no emoji for a word that starts
     * with the "x" sound, and no picture word starts with "ng", "oo" or "ou"), so that game simply
     * skips them. Bubble Pop and Tracing still teach them.
     */
    val lettersWithoutPictureWords = setOf("x", "ng", "oo", "ou")

    /** Every word with a picture, tagged with the phase of its first letter. */
    val words: List<Word> = WordPictures.emoji.map { (text, emoji) ->
        val letter = WordPictures.leadingSound(text)
        Word(
            text = text,
            firstLetter = letter,
            phase = graphemes.first { it.letter == letter }.phase,
            emoji = emoji
        )
    }
}
