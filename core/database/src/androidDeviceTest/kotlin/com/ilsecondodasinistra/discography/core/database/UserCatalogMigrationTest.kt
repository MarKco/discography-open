package com.ilsecondodasinistra.discography.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * added.db is user data (added records, purchases, shops, price history): its migrations must produce exactly the
 * schema Room expects and keep the rows. Schemas come from core/database/schemas.
 */
@RunWith(AndroidJUnit4::class)
class UserCatalogMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), UserCatalogDatabase::class.java)

    @Test
    fun aVersion1DatabaseReachesTheLatestKeepingItsRecords() {
        helper.createDatabase(DB, 1).apply {
            execSQL("INSERT INTO added_records (`key`, releaseId, recordJson, artistsJson, addedAt) VALUES ('123-2', 123, '{}', '[]', 1)")
            close()
        }
        val db = helper.runMigrationsAndValidate(DB, LATEST, true, *USER_CATALOG_MIGRATIONS)
        db.query("SELECT releaseId FROM added_records WHERE `key` = '123-2'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(123L, cursor.getLong(0))
        }
    }

    @Test
    fun everyVersionMigratesToTheLatest() {
        for (version in 2 until LATEST) {
            val name = "$DB-$version"
            helper.createDatabase(name, version).close()
            helper.runMigrationsAndValidate(name, LATEST, true, *USER_CATALOG_MIGRATIONS.drop(version - 1).toTypedArray()).close()
        }
    }

    private companion object {
        const val DB = "migration-test"
        const val LATEST = 15
    }
}
