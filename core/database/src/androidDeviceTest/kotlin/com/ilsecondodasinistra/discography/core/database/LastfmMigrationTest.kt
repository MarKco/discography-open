package com.ilsecondodasinistra.discography.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** lastfm.db costs half an hour to download again: its migrations must keep the plays. */
@RunWith(AndroidJUnit4::class)
class LastfmMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), LastfmDatabase::class.java)

    @Test
    fun aVersion1DatabaseReachesTheLatestKeepingItsPlays() {
        helper.createDatabase(DB, 1).apply {
            execSQL("INSERT INTO lastfm_albums (id, artist, album, artistKey, albumKey) VALUES (1, 'A', 'B', 'a', 'b')")
            execSQL("INSERT INTO lastfm_scrobbles (at, albumId, track) VALUES (100, 1, 'T')")
            close()
        }
        val db = helper.runMigrationsAndValidate(DB, 3, true, *LASTFM_MIGRATIONS)
        db.query("SELECT COUNT(*) FROM lastfm_scrobbles").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM lastfm_log").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM album_moods").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
    }

    private companion object {
        const val DB = "lastfm-migration-test"
    }
}
