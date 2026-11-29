package com.example.phonicsgarden.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Smart [Speaker] that plays recorded pure phoneme audio files (`res/raw/a.mp3` .. `z.mp3`)
 * using [SoundPool] for instant, low-latency playback, and falls back to [TtsSpeaker] for words or full sentences.
 */
@Singleton
class PhonemeAudioSpeaker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ttsSpeaker: TtsSpeaker
) : Speaker {

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        .build()

    private val soundMap = HashMap<String, Int>()
    private val loadedSounds = ConcurrentHashMap.newKeySet<Int>()

    private val soundFileNames: List<String> = ('a'..'z').map { it.toString() } +
        listOf("sh", "ch", "th", "wh", "ng", "oi", "oo", "ou", "long_a", "long_e", "long_i", "long_o", "long_u")

    private val soundToLetterMap = mapOf(
        "sss" to "s", "ah" to "a", "tuh" to "t", "puh" to "p", "ih" to "i", "nnn" to "n",
        "mmm" to "m", "duh" to "d", "guh" to "g", "aw" to "o", "kuh" to "c",
        "eh" to "e", "uh" to "u", "rrr" to "r", "huh" to "h", "buh" to "b", "fff" to "f",
        "juh" to "j", "lll" to "l", "kwuh" to "q", "vvv" to "v", "wuh" to "w", "ks" to "x",
        "yuh" to "y", "zzz" to "z",
        // Digraphs and long vowels: the spoken text maps to the file name in res/raw.
        "shh" to "sh", "chuh" to "ch", "thh" to "th", "whuh" to "wh", "ng" to "ng",
        "oy" to "oi", "oo" to "oo", "ow" to "ou",
        "ay" to "long_a", "ee" to "long_e", "eye" to "long_i", "oh" to "long_o", "yoo" to "long_u"
    )

    init {
        soundPool.setOnLoadCompleteListener { _, soundId, status ->
            if (status == 0) loadedSounds.add(soundId)
        }

        // Pre-load every sound file from res/raw: a.mp3 .. z.mp3, the digraphs (sh.mp3, ch.mp3 ...)
        // and the long vowels (long_a.mp3 ...).
        for (name in soundFileNames) {
            val resId = context.resources.getIdentifier(name, "raw", context.packageName)
            if (resId != 0) {
                soundMap[name] = soundPool.load(context, resId, 1)
            }
        }
    }

    override fun speak(text: String) {
        val letter = extractLetterSound(text)
        if (letter != null) {
            val soundId = soundMap[letter]
            if (soundId != null && soundId in loadedSounds) {
                soundPool.play(soundId, 1.0f, 1.0f, 1, 0, 1.0f)
                return
            }
        }

        // Fallback to Android TextToSpeech
        ttsSpeaker.speak(text)
    }

    override fun stop() {
        ttsSpeaker.stop()
    }

    private fun extractLetterSound(text: String): String? {
        val trimmed = text.trim().lowercase()
        // Case 1: Exact single letter "a" .. "z"
        if (trimmed.length == 1 && trimmed.first() in 'a'..'z') {
            return trimmed
        }
        // Case 2: Spoken sound approximation e.g. "sss", "tuh", "ah"
        val mapped = soundToLetterMap[trimmed]
        if (mapped != null) {
            return mapped
        }
        // Case 3: Prompt phrase like "Let's write the sound sss" or "Feed me something that starts with ah"
        val lastWord = trimmed.split(" ").lastOrNull()?.replace(Regex("[^a-z]"), "") ?: ""
        if (lastWord.isNotEmpty()) {
            if (lastWord.length == 1 && lastWord.first() in 'a'..'z') {
                return lastWord
            }
            val mappedLast = soundToLetterMap[lastWord]
            if (mappedLast != null) {
                return mappedLast
            }
        }
        return null
    }
}
