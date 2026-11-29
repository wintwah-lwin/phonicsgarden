package com.example.phonicsgarden.ui.games

import com.example.phonicsgarden.engine.BlendWords
import com.example.phonicsgarden.ui.games.blend.BlendPictures
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BlendPicturesTest {

    @Test
    fun everyBlendWordHasADrawnPicture() {
        BlendWords.all.forEach { assertNotNull("No picture for $it", BlendPictures.drawableFor(it)) }
    }

    @Test
    fun unknownWordsHaveNoPicture() {
        assertNull(BlendPictures.drawableFor("elephant"))
    }
}
