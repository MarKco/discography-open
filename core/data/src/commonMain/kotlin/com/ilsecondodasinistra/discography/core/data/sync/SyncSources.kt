package com.ilsecondodasinistra.discography.core.data.sync

import com.ilsecondodasinistra.discography.core.data.AddedRecordsRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.QuizRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.backup.BackupAdded
import com.ilsecondodasinistra.discography.core.data.backup.BackupDeleted
import com.ilsecondodasinistra.discography.core.data.backup.BackupListen
import com.ilsecondodasinistra.discography.core.data.backup.BackupMarket
import com.ilsecondodasinistra.discography.core.data.backup.BackupPurchase
import com.ilsecondodasinistra.discography.core.data.backup.BackupPath
import com.ilsecondodasinistra.discography.core.data.backup.BackupQuizAnswer
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import com.ilsecondodasinistra.discography.core.data.backup.BackupSettings
import com.ilsecondodasinistra.discography.core.data.backup.BackupLiveOverride
import com.ilsecondodasinistra.discography.core.data.backup.BackupMoodOverride
import com.ilsecondodasinistra.discography.core.data.backup.BackupWishlist
import com.ilsecondodasinistra.discography.core.data.backup.applyTo
import com.ilsecondodasinistra.discography.core.data.backup.toBackupSettings
import com.ilsecondodasinistra.discography.core.database.ListenDao
import com.ilsecondodasinistra.discography.core.database.ListenEntity
import com.ilsecondodasinistra.discography.core.database.LiveOverrideDao
import com.ilsecondodasinistra.discography.core.database.LiveOverrideEntity
import com.ilsecondodasinistra.discography.core.database.WishlistDao
import com.ilsecondodasinistra.discography.core.database.WishlistEntity
import com.ilsecondodasinistra.discography.core.model.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/*
 * The lists the folder sync carries. Each one turns the user's data into (id → JSON) and back; the content is the same type a
 * `.discography` file uses, so what a backup knows about a list is what the sync knows. Identities never depend on a database id or on a
 * key that can shift (`<id>-N`): a copy is "release | date added", a listen "release : start".
 */

internal object SyncKinds {
    const val ADDED = "added"
    const val REMOVED = "removed"
    const val PURCHASE = "purchase"
    const val LISTEN = "listen"
    const val WISHLIST = "wishlist"
    const val LIVE = "live"
    const val MOOD = "mood"
    const val QUIZ = "quiz"
    const val PATH = "path"
    const val MARKET = "market"
    const val SETTING = "setting"
}

/** The file of the lists that change all the time (listens, Wish-listening, quiz): a listen rewrites only that small file. */
internal const val ACTIVITY = "activity"

internal val syncJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}

private fun <T> KSerializer<T>.write(value: T): String = syncJson.encodeToString(this, value)

private fun <T> KSerializer<T>.read(text: String): T = syncJson.decodeFromString(this, text)

private fun copyId(releaseId: Long, dateAdded: String) = "$releaseId|$dateAdded"

private fun identityOf(id: String): Pair<Long, String> = id.substringBefore('|').toLong() to id.substringAfter('|')

/** Releases added from the app. Images are not carried: each device downloads its own (the record arrives with its images "pending"). */
internal class AddedSyncSource constructor(private val repository: AddedRecordsRepository) : SyncSource {
    override val kind = SyncKinds.ADDED

    override suspend fun snapshot(): Map<String, String> =
        repository.backup().associate { copyId(it.record.releaseId, it.record.dateAdded) to BackupAdded.serializer().write(it) }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        val items = upserts.mapValues { BackupAdded.serializer().read(it.value) }
        val known = repository.backup().mapTo(HashSet()) { copyId(it.record.releaseId, it.record.dateAdded) }
        val (existing, new) = items.entries.partition { it.key in known }
        if (new.isNotEmpty()) repository.restore(new.map { it.value }, replace = false)
        existing.forEach { repository.updateFromSync(it.value) }
        deletes.forEach { identityOf(it).let { (release, date) -> repository.removeAddedBySync(release, date) } }
        return emptySet()
    }
}

/** Records of the bundled catalog the user removed (the tombstone is the entity: deleting it brings the record back). */
internal class RemovedSyncSource constructor(private val repository: AddedRecordsRepository) : SyncSource {
    override val kind = SyncKinds.REMOVED

    override suspend fun snapshot(): Map<String, String> =
        repository.backupDeleted().associate { copyId(it.releaseId, it.dateAdded) to BackupDeleted.serializer().write(it) }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        if (deletes.isNotEmpty()) repository.restoreDeletedBySync(deletes.mapTo(HashSet(), ::identityOf))
        if (upserts.isEmpty()) return emptySet()
        val current = repository.backupDeleted()
        val items = upserts.mapValues { BackupDeleted.serializer().read(it.value) }
        // The key of a tombstone is unique: one that another copy of this device already holds is left out.
        val clash = items.filter { (id, item) -> current.any { it.key == item.key && copyId(it.releaseId, it.dateAdded) != id } }.keys
        repository.restoreDeleted(items.filterKeys { it !in clash }.values.toList(), replace = false)
        return clash
    }
}

/** Where, when and for how much each copy was bought. A row of a copy this device doesn't have is not taken (yet). */
internal class PurchaseSyncSource constructor(private val repository: PurchaseRepository) : SyncSource {
    override val kind = SyncKinds.PURCHASE

    /** Only what the user edited (`updatedAt` > 0): the catalog's own suggestions are the same on every device and would only make the file bigger. */
    override suspend fun snapshot(): Map<String, String> =
        repository.backup().second.filter { it.updatedAt > 0 }
            .associate { copyId(it.releaseId, it.dateAdded) to BackupPurchase.serializer().write(it) }

    /** The row says when it was edited: a catalog correction written by an update is dated with the correction, not with the day of the update. */
    override fun stampOf(payload: String): Long? = runCatching { BackupPurchase.serializer().read(payload).updatedAt }.getOrNull()

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        val left = repository.applySync(
            upserts.values.map { BackupPurchase.serializer().read(it) },
            deletes.mapTo(HashSet(), ::identityOf),
        )
        return left.mapTo(HashSet()) { copyId(it.first, it.second) }
    }
}

/** The listening history. */
internal class ListenSyncSource constructor(private val dao: ListenDao) : SyncSource {
    override val group = ACTIVITY
    override val kind = SyncKinds.LISTEN

    override suspend fun snapshot(): Map<String, String> = dao.all().associate {
        "${it.releaseId}:${it.startedAt}" to BackupListen.serializer().write(
            BackupListen(it.releaseId, it.instanceKey, null, null, it.startedAt, it.endedAt, it.listenedMs, it.durationMs, it.weight, it.source),
        )
    }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        upserts.values.map { BackupListen.serializer().read(it) }.forEach {
            dao.upsert(ListenEntity(0, it.releaseId, it.instanceKey, it.startedAt, it.endedAt, it.listenedMs, it.durationMs, it.weight, it.source))
        }
        deletes.forEach { dao.deleteAt(it.substringBefore(':').toLong(), it.substringAfter(':').toLong()) }
        return emptySet()
    }
}

/** Wish-listening. */
internal class WishlistSyncSource constructor(private val dao: WishlistDao) : SyncSource {
    override val group = ACTIVITY
    override val kind = SyncKinds.WISHLIST

    override suspend fun snapshot(): Map<String, String> =
        dao.all().associate { it.releaseId.toString() to BackupWishlist.serializer().write(BackupWishlist(it.releaseId, it.addedAt)) }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        upserts.values.map { BackupWishlist.serializer().read(it) }.forEach { dao.upsert(WishlistEntity(it.releaseId, it.addedAt)) }
        deletes.forEach { dao.delete(it.toLong()) }
        return emptySet()
    }
}

/** A person's corrections to "live" (per release; the one edited last wins when two devices disagree). */
internal class LiveOverrideSyncSource constructor(private val dao: LiveOverrideDao) : SyncSource {
    override val group = ACTIVITY
    override val kind = SyncKinds.LIVE

    override suspend fun snapshot(): Map<String, String> =
        dao.all().associate { it.releaseId.toString() to BackupLiveOverride.serializer().write(BackupLiveOverride(it.releaseId, it.state, it.updatedAt)) }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        upserts.values.map { BackupLiveOverride.serializer().read(it) }.forEach { dao.upsert(LiveOverrideEntity(it.releaseId, it.state, it.updatedAt)) }
        deletes.forEach { dao.delete(it.toLong()) }
        return emptySet()
    }
}

/** The moods set by hand on a release (per release; the one edited last wins). */
internal class MoodOverrideSyncSource constructor(private val dao: com.ilsecondodasinistra.discography.core.database.MoodOverrideDao) : SyncSource {
    override val group = ACTIVITY
    override val kind = SyncKinds.MOOD

    override suspend fun snapshot(): Map<String, String> =
        dao.all().associate { it.releaseId.toString() to BackupMoodOverride.serializer().write(BackupMoodOverride(it.releaseId, it.moods, it.updatedAt)) }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        upserts.values.map { BackupMoodOverride.serializer().read(it) }.forEach { dao.upsert(com.ilsecondodasinistra.discography.core.database.MoodOverrideEntity(it.releaseId, it.moods, it.updatedAt)) }
        deletes.forEach { dao.delete(it.toLong()) }
        return emptySet()
    }
}

/** The listening paths (by creation time; the edit time says which version wins). */
internal class PathSyncSource constructor(private val repository: PathRepository) : SyncSource {
    override val group = ACTIVITY
    override val kind = SyncKinds.PATH

    override suspend fun snapshot(): Map<String, String> =
        repository.backup().associate { it.createdAt.toString() to BackupPath.serializer().write(it.copy(active = false)) }

    override fun stampOf(payload: String): Long? = runCatching { BackupPath.serializer().read(payload).updatedAt }.getOrNull()

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        repository.applySync(upserts.values.map { BackupPath.serializer().read(it) })
        repository.deleteSync(deletes.map { it.toLong() })
        return emptySet()
    }
}

/** The quiz history (the latest answers: what one device trims, the others trim too). */
internal class QuizSyncSource constructor(private val repository: QuizRepository) : SyncSource {
    override val group = ACTIVITY
    override val kind = SyncKinds.QUIZ

    override suspend fun snapshot(): Map<String, String> =
        repository.backup().associate { it.askedAt.toString() to BackupQuizAnswer.serializer().write(it) }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        val left = repository.applySync(upserts.values.map { BackupQuizAnswer.serializer().read(it) })
        repository.deleteSync(deletes.map { it.toLong() })
        return left.mapTo(HashSet()) { it.toString() }
    }
}

/** The Discogs price history. */
internal class MarketSyncSource constructor(private val repository: MarketRepository) : SyncSource {
    override val kind = SyncKinds.MARKET

    override suspend fun snapshot(): Map<String, String> =
        repository.backup().associate { "${it.releaseId}|${it.date}" to BackupMarket.serializer().write(it) }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        repository.applySync(upserts.values.map { BackupMarket.serializer().read(it) })
        repository.deleteSync(deletes.map(::identityOf))
        return emptySet()
    }
}

/**
 * The settings of a `.discography` file, one entity per setting **that differs from its default** (id = the field name, content = its
 * value): changing a tab order on one device and a switch on another both arrive, and putting a setting back to its default is a
 * deletion that resets it elsewhere. What only makes sense on one device (sync folder, device name, intervals, notification
 * switches of the sync) isn't in `BackupSettings`, so it never travels. What each device keeps for itself (layout of the screens, folded cards, chart
 * views, device switches: [DeviceSettings.PER_DEVICE]) is in `BackupSettings` (a backup restores it) but goes in the device's own file, not here:
 * folding a card on one device must not fold it on the others.
 */
internal class SettingsSyncSource constructor(private val preferences: UserPreferencesRepository) : SyncSource {
    override val kind = SyncKinds.SETTING

    private val defaults: JsonObject = UserPreferences().toBackupSettings().toJson()

    override suspend fun snapshot(): Map<String, String> {
        val current = preferences.preferences.first().toBackupSettings().toJson()
        return current.filter { (key, value) -> key !in DeviceSettings.PER_DEVICE && defaults[key] != value }.mapValues { it.value.toString() }
    }

    override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
        val prefs = preferences.preferences.first()
        val merged = HashMap<String, kotlinx.serialization.json.JsonElement>(prefs.toBackupSettings().toJson())
        // What older versions still send for the per-device settings is ignored (and their deletion too).
        upserts.forEach { (key, value) -> if (key !in DeviceSettings.PER_DEVICE) merged[key] = syncJson.parseToJsonElement(value) }
        deletes.forEach { key -> if (key !in DeviceSettings.PER_DEVICE) defaults[key]?.let { merged[key] = it } }
        val settings = syncJson.decodeFromJsonElement(BackupSettings.serializer(), JsonObject(merged))
        preferences.restore(settings.applyTo(prefs))
        return emptySet()
    }

    override fun retired(id: String) = id in DeviceSettings.PER_DEVICE

    private fun BackupSettings.toJson(): JsonObject = syncJson.encodeToJsonElement(BackupSettings.serializer(), this).jsonObject
}
