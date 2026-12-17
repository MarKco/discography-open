package com.ilsecondodasinistra.discography.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

/**
 * The listening history downloaded from Last.fm. Not part of the catalog cache (which is wiped when its schema changes) and not part of backups or sync either:
 * it can be downloaded again, but that takes about half an hour, so it has its own file (`lastfm.db`) and evolves only through real migrations.
 */
@Database(
    entities = [LastfmAlbumEntity::class, LastfmScrobbleEntity::class, LastfmStateEntity::class, LastfmLogEntity::class, AlbumMoodEntity::class],
    version = 3,
    exportSchema = true,
)
@ConstructedBy(LastfmDatabaseConstructor::class)
abstract class LastfmDatabase : RoomDatabase() {
    abstract fun lastfmDao(): LastfmDao
    abstract fun moodDao(): MoodDao
}

// Room generates the actual for every target.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object LastfmDatabaseConstructor : RoomDatabaseConstructor<LastfmDatabase>
