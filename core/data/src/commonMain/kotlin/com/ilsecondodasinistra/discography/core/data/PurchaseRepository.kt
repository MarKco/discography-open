package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.PurchaseDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.data.backup.BackupPurchase
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import com.ilsecondodasinistra.discography.core.database.PurchaseDao
import com.ilsecondodasinistra.discography.core.database.PurchaseEntity
import com.ilsecondodasinistra.discography.core.database.ShopDao
import com.ilsecondodasinistra.discography.core.database.ShopEntity
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.PurchaseEdit
import com.ilsecondodasinistra.discography.core.model.Purchase
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.ReviewFlag
import com.ilsecondodasinistra.discography.core.model.Shop
import com.ilsecondodasinistra.discography.core.model.ShopWithCount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Where, when and for how much each copy was bought, and the shops. Kept in the user database
 * (`added.db`): the first values come from the catalog ([seedFrom]), the user's edits win.
 */
class PurchaseRepository internal constructor(
    private val purchases: PurchaseDao,
    private val shops: ShopDao,
    private val collection: CollectionDao,
) {
    /** Every purchase, by collection key. */
    fun observeAll(): Flow<Map<String, Purchase>> =
        combine(purchases.observeAll(), shops.observeAll()) { rows, shopRows ->
            val byId = shopRows.associate { it.id to Shop(it.id, it.name) }
            rows.associate { it.key to it.toPurchase(byId) }
        }

    fun observe(key: String): Flow<Purchase?> =
        combine(purchases.observe(key), shops.observeAll()) { row, shopRows ->
            row?.toPurchase(shopRows.associate { it.id to Shop(it.id, it.name) })
        }

    fun observeShops(): Flow<List<Shop>> = shops.observeAll().map { rows -> rows.map { Shop(it.id, it.name) } }

    /** Shops with the number of copies of the collection bought there, the most used first. */
    fun observeShopsWithCount(): Flow<List<ShopWithCount>> =
        combine(purchases.observeAll(), shops.observeAll(), collection.observeKeys()) { rows, shopRows, keys ->
            // Rows of copies removed from the collection stay in the database but are not counted.
            val present = keys.toHashSet()
            val counts = rows.filter { it.key in present }.groupingBy { it.shopId }.eachCount()
            shopRows.map { ShopWithCount(Shop(it.id, it.name), counts[it.id] ?: 0) }
                .sortedWith(compareByDescending<ShopWithCount> { it.copies }.thenBy { it.shop.name.lowercase() })
        }

    /**
     * Saves what the user entered for [record]'s copy. The row replaces whatever was there (the
     * catalog's suggestion included) and is no longer "to review". Only a purchase has a price.
     */
    suspend fun save(record: RecordSummary, edit: PurchaseEdit) = save(record.key, record.releaseId, record.dateAdded, edit)

    /** Same, for a copy known by its key, release and "date added" (a record just added, before it is read back). */
    suspend fun save(key: String, releaseId: Long, dateAdded: String, edit: PurchaseEdit) {
        val shopId = edit.shopName?.let(::cleanShopName)?.takeIf { it.isNotEmpty() }?.let { shopId(it) }
        purchases.upsert(
            PurchaseEntity(
                key = key,
                releaseId = releaseId,
                dateAdded = dateAdded,
                kind = edit.kind.name,
                shopId = shopId,
                date = edit.date?.toString(),
                priceCents = edit.priceCents.takeIf { edit.kind == PurchaseKind.Purchased },
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    /** "Segna come rivisto": keeps the data, drops the review flags. */
    suspend fun markReviewed(key: String) {
        purchases.get(key)?.takeIf { it.review.isNotEmpty() }?.let { purchases.upsert(it.copy(review = "", updatedAt = System.currentTimeMillis())) }
    }

    /** Every purchase (the shop by name: ids are not portable) and the names of all the shops, for a `.discography` file. */
    suspend fun backup(): Pair<List<String>, List<BackupPurchase>> {
        val names = shops.all().associate { it.id to it.name }
        val rows = purchases.all().map {
            BackupPurchase(
                key = it.key, releaseId = it.releaseId, dateAdded = it.dateAdded, kind = it.kind,
                shop = it.shopId?.let(names::get), date = it.date, priceCents = it.priceCents,
                review = it.review.split(',').filter(String::isNotEmpty), updatedAt = it.updatedAt,
            )
        }
        return shops.all().map { it.name } to rows
    }

    /** Applies the purchases of a file (see [planPurchaseRestore]); returns how many rows were written. */
    suspend fun restore(shopNames: List<String>, incoming: List<BackupPurchase>, replace: Boolean): Int {
        val plan = planPurchaseRestore(purchases.all(), incoming, collection.copyIdentities(), replace)
        // Shops first: the rows are then swapped in one transaction.
        shopNames.map(::cleanShopName).filter { it.isNotEmpty() }.distinct().forEach { shopId(it) }
        val written = plan.upserts.map { p ->
            PurchaseEntity(
                key = p.key, releaseId = p.releaseId, dateAdded = p.dateAdded, kind = p.kind,
                shopId = p.shop?.let(::cleanShopName)?.takeIf { it.isNotEmpty() }?.let { shopId(it) },
                date = p.date, priceCents = p.priceCents, review = p.review.joinToString(","), updatedAt = p.updatedAt,
            )
        }
        purchases.replace(plan.deleteKeys, written)
        return written.size
    }

    /**
     * Folder sync: writes [incoming] over the rows of the same copies and deletes the rows of the copies in [deletes] (release, "date added").
     * Returns the identities of the incoming rows whose copy this device doesn't have (yet): they are left out.
     */
    internal suspend fun applySync(incoming: List<BackupPurchase>, deletes: Set<Pair<Long, String>>): Set<Pair<Long, String>> {
        val copies = collection.copyIdentities()
        val (usable, left) = incoming.partition { p -> copies.any { it.releaseId == p.releaseId && it.dateAdded == p.dateAdded } }
        if (usable.isNotEmpty()) {
            val plan = planPurchaseRestore(purchases.all(), usable, copies, replace = false, overwrite = true)
            val written = plan.upserts.map { p ->
                PurchaseEntity(
                    key = p.key, releaseId = p.releaseId, dateAdded = p.dateAdded, kind = p.kind,
                    shopId = p.shop?.let(::cleanShopName)?.takeIf { it.isNotEmpty() }?.let { shopId(it) },
                    date = p.date, priceCents = p.priceCents, review = p.review.joinToString(","), updatedAt = p.updatedAt,
                )
            }
            purchases.replace(emptyList(), written)
        }
        if (deletes.isNotEmpty()) {
            purchases.all().filter { (it.releaseId to it.dateAdded) in deletes }.forEach { purchases.delete(it.key) }
        }
        return left.mapTo(HashSet()) { it.releaseId to it.dateAdded }
    }

    /** Creates a shop (or returns the existing one with that name, ignoring case). Null for a blank name. */
    suspend fun createShop(name: String): Long? = cleanShopName(name).takeIf { it.isNotEmpty() }?.let { shopId(it) }

    /** Renames a shop; with the name of another shop the two are merged into that one. */
    suspend fun renameShop(id: Long, name: String) {
        when (val plan = planShopRename(shops.all().map { Shop(it.id, it.name) }, id, name)) {
            is ShopRename.Rename -> shops.rename(id, plan.name)
            is ShopRename.Merge -> {
                purchases.moveShop(from = id, to = plan.into.id)
                shops.delete(id)
            }
            ShopRename.Unchanged, ShopRename.Invalid -> Unit
        }
    }

    /** Deletes a shop: its copies keep their purchase, without a shop. */
    suspend fun deleteShop(id: Long) = shops.delete(id)

    /**
     * Writes the purchases the catalog suggests for the copies that have none (see [planPurchaseSeed]).
     * [records] are the visible records of the bundled catalog: removed ones are not seeded.
     */
    internal suspend fun seedFrom(records: List<RecordDto>, ownedKeys: Set<String> = emptySet()) {
        val plan = planPurchaseSeed(records, purchases.all(), ownedKeys)
        if (plan.dropKeys.isEmpty() && plan.oldKeys.isEmpty() && plan.inserts.isEmpty() && plan.refreshed.isEmpty()) return
        val shopIds = HashMap<String, Long>()
        for (name in (plan.inserts + plan.refreshed).mapNotNull { it.purchase?.shop }.distinct()) shopIds[name] = shopId(name)
        // One transaction: a kill between deleting the shifted keys and writing them back would lose edited rows.
        purchases.replace(plan.dropKeys + plan.oldKeys, plan.rekeyed + (plan.inserts + plan.refreshed).mapNotNull { r -> r.purchase?.let { r.toEntity(it, shopIds) } })
    }

    /** The id of the shop called [name] (ignoring case), created when it does not exist. */
    private suspend fun shopId(name: String): Long {
        shops.findByName(name)?.let { return it.id }
        shops.insert(ShopEntity(name = name))
        return shops.findByName(name)?.id ?: error("Shop $name was not saved")
    }

    private fun RecordDto.toEntity(dto: PurchaseDto, shopIds: Map<String, Long>) = PurchaseEntity(
        key = instanceKey,
        releaseId = releaseId,
        dateAdded = dateAdded,
        kind = dto.kind.name,
        shopId = dto.shop?.let(shopIds::get),
        date = dto.date,
        priceCents = dto.priceCents,
        review = dto.review.joinToString(",") { it.name },
        updatedAt = dto.fixedAt,
    )

    private fun PurchaseEntity.toPurchase(shopsById: Map<Long, Shop>) = Purchase(
        key = key,
        releaseId = releaseId,
        kind = PurchaseKind.entries.firstOrNull { it.name == kind } ?: PurchaseKind.Unknown,
        shop = shopId?.let(shopsById::get),
        date = date?.let(PartialDate::parse),
        priceCents = priceCents,
        review = review.split(',').mapNotNullTo(linkedSetOf()) { name -> ReviewFlag.entries.firstOrNull { it.name == name } },
    )
}
