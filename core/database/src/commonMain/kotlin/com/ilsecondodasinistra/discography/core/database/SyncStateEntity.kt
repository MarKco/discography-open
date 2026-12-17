package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * What the folder sync knew about one entity the last time it ran (the cache that makes "only what changed" possible, and that
 * gives deletions their date): [kind] says which list it belongs to (listen, wishlist, purchase...), [id] identifies it across devices,
 * [hash] is the digest of its content as this device had it, [updatedAt] the epoch millis of its last change (the winner of a merge is the
 * newest) and [deleted] a tombstone (no content; kept for a year so that a device that was away still learns about it).
 * User data like the rest of added.db, but only a cache: with it lost the next round treats the whole device as new.
 */
@Entity("sync_state", primaryKeys = ["kind", "id"])
data class SyncStateEntity(
    val kind: String,
    val id: String,
    val hash: String,
    val updatedAt: Long,
    val deleted: Boolean,
)

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state")
    suspend fun all(): List<SyncStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<SyncStateEntity>)

    @Query("DELETE FROM sync_state WHERE kind = :kind AND id = :id")
    suspend fun delete(kind: String, id: String)

    @Query("DELETE FROM sync_state WHERE deleted = 1 AND updatedAt < :before")
    suspend fun deleteTombstonesBefore(before: Long)

    @Query("DELETE FROM sync_state")
    suspend fun deleteAll()

    /** The cache becomes exactly [rows] (one transaction, so a kill halfway can't leave it half written). */
    @Transaction
    suspend fun replaceAll(rows: List<SyncStateEntity>) {
        deleteAll()
        upsertAll(rows)
    }
}
