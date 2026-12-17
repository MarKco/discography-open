package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * A person's say on the moods of a release: [moods] is a comma separated list of `Mood` names (empty = "no mood" on purpose) and wins over what Discogs
 * and MusicBrainz say. "Automatic" is no row. Per release (copies share it). User data (added.db, in backups and in the folder sync); [updatedAt]
 * is epoch millis and settles a merge between two files.
 */
@Entity("mood_overrides")
data class MoodOverrideEntity(
    @PrimaryKey val releaseId: Long,
    val moods: String,
    val updatedAt: Long,
)

@Dao
interface MoodOverrideDao {
    @Query("SELECT * FROM mood_overrides")
    suspend fun all(): List<MoodOverrideEntity>

    @Query("SELECT * FROM mood_overrides")
    fun observeAll(): Flow<List<MoodOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MoodOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<MoodOverrideEntity>)

    @Query("DELETE FROM mood_overrides WHERE releaseId = :releaseId")
    suspend fun delete(releaseId: Long): Int

    @Query("DELETE FROM mood_overrides")
    suspend fun deleteAll()
}
