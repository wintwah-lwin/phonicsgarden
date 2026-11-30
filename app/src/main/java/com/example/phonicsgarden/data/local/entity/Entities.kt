package com.example.phonicsgarden.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A letter-sound pair taught in a phonics phase (e.g. "s" -> "sss", phase 1). */
@Entity(tableName = "graphemes")
data class Grapheme(
    @PrimaryKey val id: Long,
    val letter: String,
    /** What the text-to-speech engine says for this sound. */
    val spokenSound: String,
    val phase: Int
)

/**
 * A simple word with an emoji picture, used by Feed the Monster.
 * Every word must have a picture (enforced by the NOT NULL column), so nothing without an
 * approved picture can ever reach a child.
 */
@Entity(tableName = "words", indices = [Index(value = ["text"], unique = true)])
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val firstLetter: String,
    val phase: Int = 1,
    val emoji: String,
    /** Where the word came from: [SOURCE_BUNDLED] with the app or [SOURCE_PACK] downloaded. */
    val source: String = SOURCE_BUNDLED
) {
    companion object {
        const val SOURCE_BUNDLED = "bundled"
        const val SOURCE_PACK = "pack"
    }
}

/** One answer given by the child. Stored only on the device. */
@Entity(tableName = "attempts", indices = [Index(value = ["timestamp"])])
data class Attempt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val graphemeId: Long,
    val game: String,
    val correct: Boolean,
    val timestamp: Long
)

/** Leitner-style mastery box for each sound (0 = new, higher = better known). */
@Entity(tableName = "mastery")
data class Mastery(
    @PrimaryKey val graphemeId: Long,
    val box: Int,
    val nextReviewAt: Long
)

/**
 * What happened on one calendar day in one activity, added up. [day] is an ISO date in the
 * device's time zone (2026-11-27). Answers and correct come from scored games, [explored] counts
 * sounds and words the child listened to in unscored play (Soundboard, Flashcards). Time played
 * is kept on the [GAME_ALL] row because a play session is not tied to one game.
 * Stored only on the device.
 */
@Entity(tableName = "daily_activity", primaryKeys = ["day", "game"])
data class DailyActivity(
    val day: String,
    val game: String,
    val answers: Int,
    val correct: Int,
    val explored: Int,
    val playMillis: Long
) {
    companion object {
        /** The row that holds a day's total time played. */
        const val GAME_ALL = "all"
    }
}

/**
 * A story downloaded from the online content pack and kept so it works offline. [sentences] and
 * [pictures] hold one entry per line; the validator rejects any text containing a line break, so
 * that is safe. The stories that ship inside the app are not stored here.
 */
@Entity(tableName = "downloaded_stories")
data class DownloadedStory(
    @PrimaryKey val id: Int,
    val title: String,
    val phase: Int,
    val emoji: String,
    val description: String,
    val sentences: String,
    /** One emoji picture per sentence, or empty when the story has none. */
    val pictures: String
)

/** A flashcard word downloaded from the online content pack. [units] are the sound tiles, space separated. */
@Entity(tableName = "downloaded_flashcards")
data class DownloadedFlashcard(
    @PrimaryKey val text: String,
    val units: String,
    /** The card picture, or empty for none. */
    val emoji: String
)
