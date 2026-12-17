package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * A person's say on whether a release is a live recording: [state] is a `LiveState` name (None, Partial or Live) and wins over what the
 * catalog says. "Automatic" is no row. Per release (copies share it), like the listens. User data (added.db, in backups and in the folder sync);
 * [updatedAt] is epoch millis and settles a merge between two files.
 */
@Entity("live_overrides")
data class LiveOverrideEntity(
    @PrimaryKey val releaseId: Long,
    val state: String,
    val updatedAt: Long,
)

@Dao
interface LiveOverrideDao {
    @Query("SELECT * FROM live_overrides")
    suspend fun all(): List<LiveOverrideEntity>

    @Query("SELECT * FROM live_overrides")
    fun observeAll(): Flow<List<LiveOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: LiveOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<LiveOverrideEntity>)

    @Query("DELETE FROM live_overrides WHERE releaseId = :releaseId")
    suspend fun delete(releaseId: Long): Int

    @Query("DELETE FROM live_overrides")
    suspend fun deleteAll()
}
