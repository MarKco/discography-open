package com.ilsecondodasinistra.discography.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters

@Database(
    entities = [RecordEntity::class, ArtistEntity::class, RecordArtistEntity::class],
    version = 12,
    exportSchema = true,
)
@TypeConverters(Converters::class)
@ConstructedBy(DiscographyDatabaseConstructor::class)
abstract class DiscographyDatabase : RoomDatabase() {
    abstract fun collectionDao(): CollectionDao
}

// Room generates the actual for every target.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object DiscographyDatabaseConstructor : RoomDatabaseConstructor<DiscographyDatabase>
