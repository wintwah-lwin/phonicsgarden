package com.example.phonicsgarden.data

import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.data.local.WordPictures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordPicturesTest {

    @Test
    fun aWordStartsWithItsFirstLetter_unlessItIsListedAsOverride() {
        assertEquals("c", WordPictures.leadingSound("cat"))
        assertEquals("s", WordPictures.leadingSound("sun"))
    }

    @Test
    fun digraphWordsStartWithTheDigraphSound() {
        assertEquals("ch", WordPictures.leadingSound("chair"))
        assertEquals("ch", WordPictures.leadingSound("cherry"))
        assertEquals("sh", WordPictures.leadingSound("ship"))
        assertEquals("th", WordPictures.leadingSound("thumb"))
        assertEquals("wh", WordPictures.leadingSound("whale"))
        assertEquals("oi", WordPictures.leadingSound("oil"))
    }

    @Test
    fun longVowelWordsStartWithTheLongVowel() {
        assertEquals("ā", WordPictures.leadingSound("angel"))
        assertEquals("ē", WordPictures.leadingSound("eagle"))
        assertEquals("ī", WordPictures.leadingSound("ice"))
        assertEquals("ō", WordPictures.leadingSound("ocean"))
        assertEquals("ū", WordPictures.leadingSound("unicorn"))
    }

    @Test
    fun everyOverrideAimsAtARealSound() {
        val sounds = SeedData.graphemes.map { it.letter }.toSet()
        WordPictures.leadingSoundOverrides.forEach { (word, sound) ->
            assertTrue("$word -> $sound is not a taught sound", sound in sounds)
        }
    }

    @Test
    fun everyOverriddenBundledWordHasAPicture() {
        WordPictures.leadingSoundOverrides.keys
            .filter { it != "cherry" } // "cherry" comes from the online word pack
            .forEach { assertTrue("$it has no picture", WordPictures.emojiFor(it) != null) }
    }
}
