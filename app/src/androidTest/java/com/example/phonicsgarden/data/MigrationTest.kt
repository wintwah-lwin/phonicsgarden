package com.example.phonicsgarden.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.phonicsgarden.data.local.AppDatabase
import com.example.phonicsgarden.data.local.MIGRATION_2_3
import com.example.phonicsgarden.data.local.MIGRATION_3_4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

/**
 * Opens a real version 2 database (from the exported schema), runs the migration and checks the
 * result against the version 3 schema, so a child's earlier practice survives an app update.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val dbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    /** Noon on [day] in the device's time zone, so the rolled-up date does not depend on where the test runs. */
    private fun noon(day: LocalDate): Long =
        day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun insertAttempt(db: androidx.sqlite.db.SupportSQLiteDatabase, game: String, correct: Int, at: Long) {
        db.execSQL(
            "INSERT INTO attempts (graphemeId, game, correct, timestamp) VALUES (1, '$game', $correct, $at)"
        )
    }

    @Test
    fun migrate2To3_rollsEarlierAttemptsUpIntoTheDailyHistory() {
        val monday = LocalDate.of(2026, 11, 23)
        val tuesday = monday.plusDays(1)

        helper.createDatabase(dbName, 2).apply {
            insertAttempt(this, "bubble_pop", 1, noon(monday))
            insertAttempt(this, "bubble_pop", 0, noon(monday) + 1_000)
            insertAttempt(this, "bubble_pop", 1, noon(monday) + 2_000)
            insertAttempt(this, "tracing", 1, noon(monday) + 3_000)
            insertAttempt(this, "bubble_pop", 1, noon(tuesday))
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 3, true, MIGRATION_2_3)

        db.query("SELECT day, game, answers, correct, explored, playMillis FROM daily_activity ORDER BY day, game")
            .use { c ->
                val rows = buildList {
                    while (c.moveToNext()) {
                        add(listOf(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3), c.getInt(4), c.getLong(5)))
                    }
                }
                assertEquals(
                    listOf(
                        listOf("2026-11-23", "bubble_pop", 3, 2, 0, 0L),
                        listOf("2026-11-23", "tracing", 1, 1, 0, 0L),
                        listOf("2026-11-24", "bubble_pop", 1, 1, 0, 0L)
                    ),
                    rows
                )
            }
    }

    @Test
    fun migrate2To3_keepsTheAttemptsAndMasteryItAlreadyHad() {
        helper.createDatabase(dbName, 2).apply {
            insertAttempt(this, "bubble_pop", 1, noon(LocalDate.of(2026, 11, 23)))
            execSQL("INSERT INTO mastery (graphemeId, box, nextReviewAt) VALUES (1, 3, 1000)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 3, true, MIGRATION_2_3)

        db.query("SELECT COUNT(*) FROM attempts").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.query("SELECT box FROM mastery WHERE graphemeId = 1").use { c -> c.moveToFirst(); assertEquals(3, c.getInt(0)) }
    }

    @Test
    fun migrate2To3_withNoAttempts_givesAnEmptyHistory() {
        helper.createDatabase(dbName, 2).close()

        val db = helper.runMigrationsAndValidate(dbName, 3, true, MIGRATION_2_3)

        db.query("SELECT COUNT(*) FROM daily_activity").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
        }
    }

    @Test
    fun migrate3To4_addsTheOnlineContentTables_empty_andKeepsTheHistory() {
        helper.createDatabase(dbName, 3).apply {
            execSQL("INSERT INTO daily_activity (day, game, answers, correct, explored, playMillis) VALUES ('2026-11-23', 'bubble_pop', 4, 3, 0, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 4, true, MIGRATION_3_4)

        db.query("SELECT COUNT(*) FROM downloaded_stories").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
        db.query("SELECT COUNT(*) FROM downloaded_flashcards").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
        db.query("SELECT answers FROM daily_activity").use { c -> c.moveToFirst(); assertEquals(4, c.getInt(0)) }
    }

    @Test
    fun migrateAllTheWayFrom2To4_inOneGo() {
        helper.createDatabase(dbName, 2).apply {
            insertAttempt(this, "bubble_pop", 1, noon(LocalDate.of(2026, 11, 23)))
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 4, true, MIGRATION_2_3, MIGRATION_3_4)

        db.query("SELECT answers FROM daily_activity").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.query("SELECT COUNT(*) FROM downloaded_stories").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }
}
