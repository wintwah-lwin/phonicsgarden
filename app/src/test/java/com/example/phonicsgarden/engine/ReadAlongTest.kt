package com.example.phonicsgarden.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAlongTest {

    @Test
    fun longerWordsStayLitLonger() {
        assertTrue(ReadAlong.wordDurationMillis("frog") > ReadAlong.wordDurationMillis("a"))
    }

    @Test
    fun phraseEndingPunctuationAddsAPause() {
        val plain = ReadAlong.wordDurationMillis("mat")
        assertEquals(plain + ReadAlong.PHRASE_PAUSE_MS, ReadAlong.wordDurationMillis("mat."))
        assertEquals(plain + ReadAlong.PHRASE_PAUSE_MS, ReadAlong.wordDurationMillis("mat!"))
    }

    @Test
    fun punctuationIsNotCountedAsALetter() {
        assertEquals(
            ReadAlong.BASE_MS + 3 * ReadAlong.PER_LETTER_MS + ReadAlong.PHRASE_PAUSE_MS,
            ReadAlong.wordDurationMillis("mat.")
        )
    }

    @Test
    fun oneDurationPerWord_andExtraSpacesAreIgnored() {
        assertEquals(listOf("Pat", "sat", "on", "a", "mat."), ReadAlong.words("Pat sat  on a mat."))
        assertEquals(5, ReadAlong.durations("Pat sat  on a mat.").size)
    }
}
