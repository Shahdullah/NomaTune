/*
 * NomaTune (2026)
 * © Shahdullah — github.com/shahdullah
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Based on ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.shahdullah.nomatune.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Proves the v31 → v32 migration (badge_unlock) works against the real
 * schema: a v31 database gains the badge_unlock table with its columns,
 * exactly as a user's on-device upgrade would.
 *
 * Run with: ./gradlew connectedGmsMobileArm64DebugAndroidTest (device required)
 */
@RunWith(AndroidJUnit4::class)
class BadgeUnlockMigrationTest {
    @get:Rule
    val helper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            InternalDatabase::class.java,
        )

    @Test
    fun migrate31To32_createsBadgeUnlockTable() {
        // Build a real v31 database from the exported schema (androidTest assets).
        val db = helper.createDatabase(TEST_DB, 31)

        // Apply the exact migration the app registers for 31 → 32.
        UniversalMigration(InstrumentationRegistry.getInstrumentation().targetContext, 31, 32)
            .migrate(db)

        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'badge_unlock'")
            .use { cursor -> assertTrue("badge_unlock missing after migration", cursor.moveToFirst()) }

        // id is the primary key; unlockedAt stores the earn time (A2 schema).
        val columns = mutableSetOf<String>()
        db.query("PRAGMA table_info(badge_unlock)").use { cursor ->
            while (cursor.moveToNext()) columns += cursor.getString(1)
        }
        assertTrue("id column missing", "id" in columns)
        assertTrue("unlockedAt column missing", "unlockedAt" in columns)

        db.close()
    }

    companion object {
        private const val TEST_DB = "migration-test.db"
    }
}
