package com.example.phonicsgarden.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 1 -> 2.
 *
 * - `words` is rebuilt: every word now needs an emoji picture (NOT NULL) and records its source
 *   (bundled or downloaded). The table is only a cache of learning content, so it is dropped and
 *   re-seeded on the next launch rather than copied. Children's progress tables are untouched.
 * - `attempts` gets an index on `timestamp` so the per-day statistics query stays fast.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `words`")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `words` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`text` TEXT NOT NULL, " +
                "`firstLetter` TEXT NOT NULL, " +
                "`phase` INTEGER NOT NULL, " +
                "`emoji` TEXT NOT NULL, " +
                "`source` TEXT NOT NULL)"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_words_text` ON `words` (`text`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_attempts_timestamp` ON `attempts` (`timestamp`)")
    }
}

/**
 * Version 2 -> 3: a per-day history.
 *
 * Adds `daily_activity` (one row per day and activity) so the Progress screen can show trends,
 * time played and the unscored activities. Existing `attempts` are rolled up into it so a child's
 * earlier practice appears in the history straight away. Nothing is dropped or changed.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `daily_activity` (" +
                "`day` TEXT NOT NULL, " +
                "`game` TEXT NOT NULL, " +
                "`answers` INTEGER NOT NULL, " +
                "`correct` INTEGER NOT NULL, " +
                "`explored` INTEGER NOT NULL, " +
                "`playMillis` INTEGER NOT NULL, " +
                "PRIMARY KEY(`day`, `game`))"
        )
        db.execSQL(
            """
            INSERT INTO daily_activity (day, game, answers, correct, explored, playMillis)
            SELECT date(timestamp / 1000, 'unixepoch', 'localtime'), game, COUNT(*), SUM(correct), 0, 0
            FROM attempts
            GROUP BY date(timestamp / 1000, 'unixepoch', 'localtime'), game
            """.trimIndent()
        )
    }
}

/**
 * Version 3 -> 4: online content. Adds `downloaded_stories` and `downloaded_flashcards`, which hold
 * the extra stories and flashcard words fetched from the content packs so they work offline.
 * Both start empty; nothing existing is touched.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `downloaded_stories` (" +
                "`id` INTEGER NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`phase` INTEGER NOT NULL, " +
                "`emoji` TEXT NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`sentences` TEXT NOT NULL, " +
                "`pictures` TEXT NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `downloaded_flashcards` (" +
                "`text` TEXT NOT NULL, " +
                "`units` TEXT NOT NULL, " +
                "`emoji` TEXT NOT NULL, " +
                "PRIMARY KEY(`text`))"
        )
    }
}

val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
