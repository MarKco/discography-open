package com.ilsecondodasinistra.discography.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

/**
 * Personal listening history. Unlike [DiscographyDatabase] this is user data, not a cache:
 * it is kept in its own file (`listening.db`, included in Android backups) and must only
 * evolve through real migrations, never destructive ones.
 */
@Database(
    entities = [ListenEntity::class],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(ListeningDatabaseConstructor::class)
abstract class ListeningDatabase : RoomDatabase() {
    abstract fun listenDao(): ListenDao
}

// Room generates the actual for every target.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object ListeningDatabaseConstructor : RoomDatabaseConstructor<ListeningDatabase>
