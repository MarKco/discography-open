package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * What Discogs said a release was worth on [takenAt] (`yyyy-MM-dd`): the price history. User data like
 * the purchases: the catalog ships the first snapshot, the app adds one at every refresh and old ones
 * are never dropped. [pricesJson] maps a `MediaCondition` code to euro cents (suggested prices);
 * [lowestCents] is the lowest price asked for a copy and [forSale] how many copies were for sale.
 */
@Entity("market_snapshots", primaryKeys = ["releaseId", "takenAt"])
data class MarketSnapshotEntity(
    val releaseId: Long,
    val takenAt: String,
    val pricesJson: String,
    val lowestCents: Int?,
    val forSale: Int?,
)

@Dao
interface MarketSnapshotDao {
    /** The newest snapshot of every release. */
    @Query(
        """
        SELECT m.* FROM market_snapshots m
        JOIN (SELECT releaseId, MAX(takenAt) AS takenAt FROM market_snapshots GROUP BY releaseId) latest
          ON m.releaseId = latest.releaseId AND m.takenAt = latest.takenAt
        """,
    )
    fun observeLatest(): Flow<List<MarketSnapshotEntity>>

    @Query("SELECT * FROM market_snapshots WHERE releaseId = :releaseId ORDER BY takenAt DESC LIMIT 1")
    fun observeLatest(releaseId: Long): Flow<MarketSnapshotEntity?>

    @Query("SELECT * FROM market_snapshots ORDER BY takenAt")
    suspend fun all(): List<MarketSnapshotEntity>

    @Query("SELECT * FROM market_snapshots ORDER BY takenAt")
    fun observeAll(): Flow<List<MarketSnapshotEntity>>

    @Query("SELECT MAX(takenAt) FROM market_snapshots")
    fun observeLastDate(): Flow<String?>

    @Query("SELECT releaseId FROM market_snapshots WHERE takenAt = :date")
    suspend fun releasesOn(date: String): List<Long>

    /** A snapshot already stored for that release and day is kept (the catalog's first one). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoring(snapshots: List<MarketSnapshotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: MarketSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(snapshots: List<MarketSnapshotEntity>)

    @Query("DELETE FROM market_snapshots WHERE releaseId = :releaseId AND takenAt = :takenAt")
    suspend fun delete(releaseId: Long, takenAt: String)

    @Query("DELETE FROM market_snapshots")
    suspend fun deleteAll()

    /** The whole history becomes [snapshots], in one transaction (it can't be downloaded again). */
    @Transaction
    suspend fun replaceAll(snapshots: List<MarketSnapshotEntity>) {
        deleteAll()
        insertAllIgnoring(snapshots)
    }
}
