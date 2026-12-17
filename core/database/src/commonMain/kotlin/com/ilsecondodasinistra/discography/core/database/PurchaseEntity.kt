package com.ilsecondodasinistra.discography.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** A shop, fair or website the user buys records from. Names are unique ignoring case. */
@Entity("shops", indices = [Index(value = ["name"], unique = true)])
data class ShopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
)

/**
 * Where, when and for how much one copy of the collection was bought. User data like the listens:
 * the catalog only suggests a first value (`PurchaseDto`), the rows here are never overwritten by a
 * reseed. [releaseId] and [dateAdded] identify the copy even if its [key] (`<id>-N`) shifts when the
 * catalog is rebuilt (same trick as `deleted_records`).
 *
 * [kind] is a `PurchaseKind` name, [date] a `PartialDate` (`2016`, `2016-03`, `2016-03-17`), [review]
 * the comma-separated `ReviewFlag` names still to be checked (empty = nothing to review).
 */
@Entity(
    "purchases",
    foreignKeys = [ForeignKey(ShopEntity::class, parentColumns = ["id"], childColumns = ["shopId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("shopId")],
)
data class PurchaseEntity(
    @PrimaryKey val key: String,
    val releaseId: Long,
    val dateAdded: String,
    val kind: String,
    val shopId: Long?,
    val date: String?,
    val priceCents: Int?,
    @ColumnInfo(defaultValue = "") val review: String = "",
    /** Epoch millis of the last edit by the user; 0 for a suggestion of the catalog. A backup merge keeps the newer row. */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchases")
    suspend fun all(): List<PurchaseEntity>

    @Query("SELECT * FROM purchases")
    fun observeAll(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases WHERE `key` = :key")
    suspend fun get(key: String): PurchaseEntity?

    @Query("SELECT * FROM purchases WHERE `key` = :key")
    fun observe(key: String): Flow<PurchaseEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(purchase: PurchaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(purchases: List<PurchaseEntity>)

    @Query("UPDATE purchases SET shopId = :to WHERE shopId = :from")
    suspend fun moveShop(from: Long, to: Long)

    @Query("DELETE FROM purchases WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM purchases")
    suspend fun deleteAll()

    /** Deletes [keys] and writes [rows] in one transaction: a kill in between must not lose the user's purchases. */
    @Transaction
    suspend fun replace(keys: Collection<String>, rows: List<PurchaseEntity>) {
        keys.forEach { delete(it) }
        upsertAll(rows)
    }
}

@Dao
interface ShopDao {
    @Query("SELECT * FROM shops ORDER BY name")
    suspend fun all(): List<ShopEntity>

    @Query("SELECT * FROM shops ORDER BY name")
    fun observeAll(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shops WHERE name = :name")
    suspend fun findByName(name: String): ShopEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(shop: ShopEntity): Long

    @Query("UPDATE shops SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM shops WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM shops")
    suspend fun deleteAll()
}
