package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ListenDao {
    @Query("SELECT * FROM listens ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<ListenEntity>>

    @Query("SELECT * FROM listens WHERE releaseId = :releaseId ORDER BY startedAt DESC")
    fun observeRelease(releaseId: Long): Flow<List<ListenEntity>>

    @Query("SELECT * FROM listens ORDER BY startedAt DESC")
    suspend fun all(): List<ListenEntity>

    /** Sum of the weights (1 per full listen, ½ per half one), without loading the history. */
    @Query("SELECT COALESCE(SUM(weight), 0) FROM listens")
    fun observeTotalWeight(): Flow<Float>

    /** Returns the row id, or -1 when a listen with the same release and start already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(listen: ListenEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(listens: List<ListenEntity>): List<Long>

    /** Folder sync: the listen of the same release and start is replaced by the incoming one. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(listen: ListenEntity)

    /** Folder sync: a listen is identified across devices by release and start. */
    @Query("DELETE FROM listens WHERE releaseId = :releaseId AND startedAt = :startedAt")
    suspend fun deleteAt(releaseId: Long, startedAt: Long)

    @Update(onConflict = OnConflictStrategy.IGNORE)
    suspend fun update(listen: ListenEntity)

    @Query("DELETE FROM listens WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM listens")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(listens: List<ListenEntity>) {
        deleteAll()
        insertAll(listens)
    }
}
