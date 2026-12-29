package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * A release the user wants to listen to ("Wish-listening"). Per release, like the listens: copies share the entry.
 * User data (added.db, in backups); [addedAt] is epoch millis and orders the list, most recent first.
 */
@Entity("wishlist")
data class WishlistEntity(
    @PrimaryKey val releaseId: Long,
    val addedAt: Long,
)

@Dao
interface WishlistDao {
    @Query("SELECT * FROM wishlist ORDER BY addedAt DESC")
    suspend fun all(): List<WishlistEntity>

    @Query("SELECT * FROM wishlist ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WishlistEntity>>

    /** Adding a release already in the list keeps its original date. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: WishlistEntity): Long

    /** Folder sync: the incoming entry (and its date) replaces the current one. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WishlistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entries: List<WishlistEntity>)

    @Query("DELETE FROM wishlist WHERE releaseId = :releaseId")
    suspend fun delete(releaseId: Long): Int

    @Query("DELETE FROM wishlist")
    suspend fun deleteAll()

    /** The whole list becomes [entries], in one transaction. */
    @Transaction
    suspend fun replaceAll(entries: List<WishlistEntity>) {
        deleteAll()
        insertAll(entries)
    }
}
