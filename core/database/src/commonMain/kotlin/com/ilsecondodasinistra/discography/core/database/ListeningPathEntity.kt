package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * A listening path: the releases to listen to one after the other ([releaseIdsJson], a JSON list of release ids) and the rules
 * it was drawn with ([filterJson]). User data (added.db, in backups). [createdAt] (epoch millis) identifies it across devices;
 * [playedUpTo] is the index of the last stop put on the turntable (-1 = none yet); at most one path is [active].
 */
@Entity(tableName = "listening_paths", indices = [Index(value = ["createdAt"], unique = true)])
data class ListeningPathEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val filterJson: String,
    val releaseIdsJson: String,
    val playedUpTo: Int,
    val active: Boolean,
)

@Dao
interface ListeningPathDao {
    @Query("SELECT * FROM listening_paths ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ListeningPathEntity>>

    @Query("SELECT * FROM listening_paths ORDER BY updatedAt ASC")
    suspend fun all(): List<ListeningPathEntity>

    @Query("SELECT * FROM listening_paths WHERE active = 1 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun active(): ListeningPathEntity?

    @Query("SELECT * FROM listening_paths WHERE createdAt = :createdAt")
    suspend fun at(createdAt: Long): ListeningPathEntity?

    /** Returns the row id, or -1 when a path with the same time already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(path: ListeningPathEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(path: ListeningPathEntity): Long

    @Query("UPDATE listening_paths SET active = 0 WHERE active = 1")
    suspend fun deactivateAll()

    @Query("DELETE FROM listening_paths WHERE createdAt = :createdAt")
    suspend fun deleteAt(createdAt: Long)

    @Query("DELETE FROM listening_paths")
    suspend fun deleteAll()

    /** Keeps the [keep] most recently updated paths. */
    @Query("DELETE FROM listening_paths WHERE id NOT IN (SELECT id FROM listening_paths ORDER BY updatedAt DESC LIMIT :keep)")
    suspend fun trim(keep: Int)

    /** Makes [path] the only active one. */
    @Transaction
    suspend fun activate(path: ListeningPathEntity) {
        deactivateAll()
        upsert(path.copy(active = true))
    }

    @Transaction
    suspend fun replaceAll(paths: List<ListeningPathEntity>) {
        deleteAll()
        paths.forEach { upsert(it.copy(id = 0)) }
    }
}
