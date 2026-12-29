package com.ilsecondodasinistra.discography.core.data.listening

import com.ilsecondodasinistra.discography.core.data.AppDataStores
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ilsecondodasinistra.discography.core.data.WishlistRepository
import com.ilsecondodasinistra.discography.core.database.ListenDao
import com.ilsecondodasinistra.discography.core.database.ListenEntity
import com.ilsecondodasinistra.discography.core.model.NowPlaying
import com.ilsecondodasinistra.discography.core.model.SideTrack
import com.ilsecondodasinistra.discography.core.model.Record
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Reacts to a record being put on or taken off (notification, end alarm, widgets). */
/** Redraws what shows the record on the turntable (the Android notification) after the app started; the desktop has none. */
interface NowPlayingRefresher {
    suspend fun refresh(nowPlaying: NowPlaying?)
}

interface NowPlayingListener {
    suspend fun onNowPlayingChanged(nowPlaying: NowPlaying?)

    /** Once a minute while a record is on (progress, remaining time). */
    suspend fun onTick(nowPlaying: NowPlaying) = Unit
}

/**
 * The (virtual) turntable: at most one record is on at a time. Only the start time is stored,
 * so the state survives process death; when a session ends it becomes a [ListenEntity] if it
 * passed the [ListenWeight] thresholds.
 */
class NowPlayingController internal constructor(
    stores: AppDataStores,
    private val dao: ListenDao,
    private val wishlist: WishlistRepository,
    private val listeners: Set<@JvmSuppressWildcards NowPlayingListener>,
) {
    private val store = stores.nowPlaying
    private val mutex = Mutex()

    /** The record on the turntable, null when idle (an elapsed session is reported as idle). */
    val nowPlaying: Flow<NowPlaying?> = store.data.map { it.toNowPlaying() }.distinctUntilChanged()

    suspend fun current(): NowPlaying? = store.data.first().toNowPlaying()

    /** What [play] replaced, so [undo] can put it back: the record that was on, and the listen its end was counted as (null when it counted for nothing). */
    class Replaced internal constructor(internal val previous: NowPlaying?, internal val listenId: Long?)

    /**
     * Puts [record] on, closing (and counting) the record that was playing. [elapsedMs] = the record is already that far in (a recognised song half way through a side):
     * the session starts that much earlier, so the time left and the end alarm are right. [side] = only that side is on the platter: its length and tracks are the session's.
     */
    suspend fun play(record: Record, now: Long = System.currentTimeMillis(), elapsedMs: Long = 0, side: RecordPosition.SideSession? = null, recognized: Boolean = false): Replaced {
        // Put on by hand it starts from the beginning: the sides are known when every track has a time (the reminder to turn it over needs them).
        val session = side ?: if (recognized) null else RecordPosition.wholeSession(record)
        val duration = session?.let { RecordDuration(it.durationMs, it.firstTrackMs, estimated = false) } ?: RecordDuration.of(record)
        val playing = NowPlaying(
            releaseId = record.summary.releaseId,
            instanceKey = record.summary.key,
            title = record.summary.title,
            artist = record.summary.artist,
            coverPath = record.summary.cover?.thumbPath,
            startedAt = now - elapsedMs.coerceAtLeast(0),
            durationMs = duration.totalMs,
            firstTrackMs = duration.firstTrackMs,
            side = session?.tracks.orEmpty(),
            recognized = recognized,
        )
        var replaced: Replaced
        mutex.withLock {
            val previous = current()
            val listenId = previous?.let { close(it, now) }
            replaced = Replaced(previous, listenId)
            write(playing)
        }
        // The wish is granted: the record leaves the Wish-listening list.
        wishlist.grant(playing.releaseId, playing.title)
        notifyListeners(playing)
        return replaced
    }

    /** Takes back a [play]: the record on goes away without counting, the one it replaced is back with its own start, and the listen its end had made is deleted. */
    suspend fun undo(replaced: Replaced) {
        val restored = mutex.withLock {
            replaced.listenId?.let { dao.delete(it) }
            store.edit { it.clear() }
            replaced.previous?.also { write(it) }
        }
        notifyListeners(restored)
    }

    private suspend fun write(playing: NowPlaying) {
        store.edit { prefs ->
            prefs[RELEASE_ID] = playing.releaseId
            prefs[INSTANCE_KEY] = playing.instanceKey
            prefs[TITLE] = playing.title
            prefs[ARTIST] = playing.artist
            playing.coverPath?.let { prefs[COVER] = it } ?: prefs.remove(COVER)
            prefs[STARTED_AT] = playing.startedAt
            prefs[DURATION] = playing.durationMs
            prefs[FIRST_TRACK] = playing.firstTrackMs
            if (playing.side.isEmpty()) prefs.remove(SIDE) else prefs[SIDE] = SideTrack.encode(playing.side)
            if (playing.recognized) prefs[RECOGNIZED] = true else prefs.remove(RECOGNIZED)
        }
    }

    /** "Interrompi ascolto": counts what was listened so far. */
    suspend fun stop(now: Long = System.currentTimeMillis()) {
        val stopped = mutex.withLock {
            val playing = current() ?: return
            close(playing, now)
            true
        }
        if (stopped) notifyListeners(null)
    }

    /** Closes the session when the record has reached its end (alarm, app start, widgets). */
    suspend fun finishIfElapsed(now: Long = System.currentTimeMillis()) {
        // Checked under the lock: a "Metti su" racing with the alarm must not see its new record closed.
        val finished = mutex.withLock {
            val playing = current() ?: return
            if (now < playing.endsAt) return
            close(playing, now)
            true
        }
        if (finished) notifyListeners(null)
    }

    /**
     * "Ho girato il disco" / "ho cambiato disco": the next side starts now, not at the time the session had planned for it. Only while the record is being
     * turned over; the tracks that follow (and the end of the session) move with it. [next] = the track the answer is about (the notification): it is taken also
     * when that side was already thought to be playing, because whoever is in another room gets to the turntable late.
     */
    suspend fun confirmChange(now: Long = System.currentTimeMillis(), next: Int? = null) {
        val updated = mutex.withLock {
            val playing = current() ?: return
            val index = next ?: playing.changeIndexAt(now) ?: return
            val moved = playing.sideStartedAt(index, now) ?: return
            write(moved)
            moved
        }
        notifyListeners(updated)
    }

    /**
     * "Siamo qui": the track [position] / [title] of the session starts now, from its beginning. The session is shifted, nothing else changes. Returns the session as it
     * was, for [restore]; null when the record on isn't one with known tracks, or has no such track.
     */
    suspend fun startTrack(position: String, title: String, now: Long = System.currentTimeMillis()): NowPlaying? {
        val previous: NowPlaying
        val updated = mutex.withLock {
            val playing = current() ?: return null
            val track = playing.side.firstOrNull { it.position == position && it.title == title } ?: return null
            previous = playing
            playing.copy(startedAt = now - track.startMs).also { write(it) }
        }
        notifyListeners(updated)
        return previous
    }

    /** Puts back the session as it was before [startTrack], if that record is still on. */
    suspend fun restore(previous: NowPlaying) {
        val restored = mutex.withLock {
            if (current()?.releaseId != previous.releaseId) return
            write(previous)
            previous
        }
        notifyListeners(restored)
    }

    /** Forwards the once-a-minute refresh to the listeners. */
    suspend fun tick() {
        val playing = current() ?: return
        listeners.forEach { runCatching { it.onTick(playing) } }
    }

    /** Counts the session when it earned a listen; returns the id of the listen, null when it counted for nothing. */
    private suspend fun close(playing: NowPlaying, now: Long): Long? {
        val elapsed = (now - playing.startedAt).coerceIn(0, playing.durationMs)
        // What was played: the pauses of a change of side or disc are not listening.
        val listened = playing.activeAt(now)
        val weight = ListenWeight.of(listened, RecordDuration(playing.activeDurationMs, playing.firstTrackMs, estimated = false))
        var id: Long? = null
        if (weight != null) {
            id = dao.insert(
                ListenEntity(
                    releaseId = playing.releaseId,
                    instanceKey = playing.instanceKey,
                    startedAt = playing.startedAt,
                    endedAt = playing.startedAt + elapsed,
                    listenedMs = listened,
                    durationMs = playing.activeDurationMs,
                    weight = weight,
                    source = if (playing.recognized) ListenEntity.SOURCE_RECOGNIZED else ListenEntity.SOURCE_NOW_PLAYING,
                ),
            ).takeIf { it > 0 }
        }
        store.edit { it.clear() }
        return id
    }

    private suspend fun notifyListeners(nowPlaying: NowPlaying?) {
        listeners.forEach { runCatching { it.onNowPlayingChanged(nowPlaying) } }
    }

    private fun androidx.datastore.preferences.core.Preferences.toNowPlaying(): NowPlaying? {
        val releaseId = this[RELEASE_ID] ?: return null
        return NowPlaying(
            releaseId = releaseId,
            instanceKey = this[INSTANCE_KEY] ?: return null,
            title = this[TITLE].orEmpty(),
            artist = this[ARTIST].orEmpty(),
            coverPath = this[COVER],
            startedAt = this[STARTED_AT] ?: return null,
            durationMs = this[DURATION] ?: return null,
            firstTrackMs = this[FIRST_TRACK] ?: 0,
            side = SideTrack.decode(this[SIDE]),
            recognized = this[RECOGNIZED] == true,
        )
    }

    private companion object {
        val RELEASE_ID = longPreferencesKey("release_id")
        val INSTANCE_KEY = stringPreferencesKey("instance_key")
        val TITLE = stringPreferencesKey("title")
        val ARTIST = stringPreferencesKey("artist")
        val COVER = stringPreferencesKey("cover")
        val STARTED_AT = longPreferencesKey("started_at")
        val DURATION = longPreferencesKey("duration")
        val FIRST_TRACK = longPreferencesKey("first_track")
        val SIDE = stringPreferencesKey("side")
        val RECOGNIZED = booleanPreferencesKey("recognized")
    }
}
