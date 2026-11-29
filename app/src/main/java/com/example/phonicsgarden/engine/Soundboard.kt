package com.example.phonicsgarden.engine

import com.example.phonicsgarden.data.local.entity.Grapheme

/** One block of keys on the soundboard. */
data class SoundboardSection(val title: String, val hint: String?, val sounds: List<Grapheme>)

/** Lays out every sound the app teaches for the soundboard: letters, digraphs, then long vowels. */
object Soundboard {

    fun sections(all: List<Grapheme>): List<SoundboardSection> {
        fun inMode(mode: SoundSelection.Mode) = all.filter { SoundSelection.modeOf(it) == mode }
        return listOf(
            SoundboardSection(
                title = "🔤 Letters",
                hint = null,
                sounds = inMode(SoundSelection.Mode.LETTERS).sortedBy { it.letter }
            ),
            SoundboardSection(
                title = "🔗 Digraphs",
                hint = "Two letters, one sound",
                sounds = inMode(SoundSelection.Mode.DIGRAPHS).sortedBy { it.id }
            ),
            SoundboardSection(
                title = "🌟 Long vowels",
                hint = "The vowel says its name",
                sounds = inMode(SoundSelection.Mode.LONG_VOWELS).sortedBy { it.id }
            )
        ).filter { it.sounds.isNotEmpty() }
    }
}
