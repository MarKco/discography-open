package com.ilsecondodasinistra.discography.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * A record of the bundled catalog the user removed. The catalog database is rebuilt from the assets
 * at every reseed, so removals live here (user data, in backups) and are applied by `CatalogSeeder`.
 * [dateAdded] (the Discogs "date added" string) identifies the copy even if the key of a duplicate
 * (`<id>-N`) shifts when the catalog is rebuilt. Title, artist and cover are a snapshot to list the
 * removed records without the catalog.
 */
@Entity("deleted_records")
data class DeletedRecordEntity(
    @PrimaryKey val key: String,
    val releaseId: Long,
    val dateAdded: String,
    val deletedAt: Long,
    @ColumnInfo(defaultValue = "") val title: String = "",
    @ColumnInfo(defaultValue = "") val artist: String = "",
    val coverThumbPath: String? = null,
)

@Dao
interface DeletedRecordDao {
    @Query("SELECT * FROM deleted_records ORDER BY deletedAt")
    suspend fun all(): List<DeletedRecordEntity>

    @Query("SELECT * FROM deleted_records ORDER BY deletedAt DESC")
    fun observeAll(): Flow<List<DeletedRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: DeletedRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<DeletedRecordEntity>)

    @Query("DELETE FROM deleted_records WHERE key IN (:keys)")
    suspend fun delete(keys: Collection<String>)

    @Query("DELETE FROM deleted_records")
    suspend fun deleteAll()

    /** The removals become [records], in one transaction: losing them would bring the removed records back at the next reseed. */
    @Transaction
    suspend fun replaceAll(records: List<DeletedRecordEntity>) {
        deleteAll()
        insertAll(records)
    }
}
