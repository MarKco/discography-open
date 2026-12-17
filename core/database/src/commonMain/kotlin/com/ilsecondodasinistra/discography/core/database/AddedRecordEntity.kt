package com.ilsecondodasinistra.discography.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * A release added from the app (a Discogs URL), as opposed to the catalog bundled in the APK.
 * [recordJson] is a `RecordDto`, [artistsJson] a list of `ArtistDto` (the main artists' details).
 */
@Entity("added_records")
data class AddedRecordEntity(
    @PrimaryKey val key: String,
    val releaseId: Long,
    val recordJson: String,
    val artistsJson: String,
    val addedAt: Long,
    /** Imported from a backup: the images still have to be downloaded from Discogs. */
    @ColumnInfo(defaultValue = "0") val imagesPending: Boolean = false,
)

@Dao
interface AddedRecordDao {
    @Query("SELECT * FROM added_records ORDER BY addedAt")
    suspend fun all(): List<AddedRecordEntity>

    @Query("SELECT * FROM added_records WHERE imagesPending = 1 ORDER BY addedAt")
    suspend fun pending(): List<AddedRecordEntity>

    @Query("SELECT COUNT(*) FROM added_records WHERE imagesPending = 1")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM added_records WHERE imagesPending = 1")
    suspend fun pendingCount(): Int

    @Query("DELETE FROM added_records")
    suspend fun deleteAll()

    @Query("SELECT key FROM added_records")
    fun observeKeys(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: AddedRecordEntity)

    @Query("DELETE FROM added_records WHERE key = :key")
    suspend fun delete(key: String)

    /** Rewrites the record of [key] only if it still exists: a background job must not bring back a record the user just removed. */
    @Query("UPDATE added_records SET recordJson = :recordJson WHERE key = :key")
    suspend fun updateRecordJson(key: String, recordJson: String)

    /** The record and artists after their images were downloaded, in one statement (only if the row still exists). */
    @Query("UPDATE added_records SET recordJson = :recordJson, artistsJson = :artistsJson, imagesPending = :imagesPending WHERE key = :key")
    suspend fun updateContent(key: String, recordJson: String, artistsJson: String, imagesPending: Boolean)

    @Query("UPDATE added_records SET imagesPending = :pending WHERE key = :key")
    suspend fun setImagesPending(key: String, pending: Boolean)

    /** Same as [updateRecordJson] for the artists' details. */
    @Query("UPDATE added_records SET artistsJson = :artistsJson WHERE key = :key")
    suspend fun updateArtistsJson(key: String, artistsJson: String)
}
