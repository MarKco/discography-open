package com.ilsecondodasinistra.discography.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

/**
 * Releases added from the app, tombstones of removed catalog records, shops, purchases, the Discogs price history, the Wish-listening list, the corrections to "live", the quiz answers, the listening paths and the cache of the folder sync. User data like [ListeningDatabase]: its own file (`added.db`,
 * included in Android backups), real migrations only. [DiscographyDatabase] is rebuilt from the
 * assets and from this one, which is the source of truth for added records.
 */
@Database(
    entities = [AddedRecordEntity::class, DeletedRecordEntity::class, ShopEntity::class, PurchaseEntity::class, MarketSnapshotEntity::class, WishlistEntity::class, QuizAnswerEntity::class, SyncStateEntity::class, LiveOverrideEntity::class, AddedSongTextEntity::class, ListeningPathEntity::class, MoodOverrideEntity::class],
    version = 15,
    exportSchema = true,
)
@ConstructedBy(UserCatalogDatabaseConstructor::class)
abstract class UserCatalogDatabase : RoomDatabase() {
    abstract fun wishlistDao(): WishlistDao
    abstract fun liveOverrideDao(): LiveOverrideDao
    abstract fun moodOverrideDao(): MoodOverrideDao
    abstract fun addedSongTextDao(): AddedSongTextDao
    abstract fun syncStateDao(): SyncStateDao
    abstract fun quizAnswerDao(): QuizAnswerDao
    abstract fun listeningPathDao(): ListeningPathDao
    abstract fun addedRecordDao(): AddedRecordDao
    abstract fun deletedRecordDao(): DeletedRecordDao
    abstract fun shopDao(): ShopDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun marketSnapshotDao(): MarketSnapshotDao
}

// Room generates the actual for every target.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object UserCatalogDatabaseConstructor : RoomDatabaseConstructor<UserCatalogDatabase>
