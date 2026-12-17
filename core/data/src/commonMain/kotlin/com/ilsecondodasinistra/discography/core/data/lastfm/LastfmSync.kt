package com.ilsecondodasinistra.discography.core.data.lastfm

import com.ilsecondodasinistra.discography.core.database.LastfmAlbumEntity
import com.ilsecondodasinistra.discography.core.database.LastfmDao
import com.ilsecondodasinistra.discography.core.database.LastfmScrobbleEntity
import com.ilsecondodasinistra.discography.core.database.LastfmStateEntity
import com.ilsecondodasinistra.discography.core.model.LastfmNames
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

/** How far a download is: [done] of [total] plays of this run (total null until Last.fm said it). */
data class LastfmProgress(val done: Int = 0, val total: Int? = null)

/** What a run did. [complete] = the whole history is stored (the first download is over). */
data class LastfmRun(val added: Int, val complete: Boolean)

/**
 * Downloads the plays of a Last.fm user into `lastfm.db`, and the length of the albums that need it. Resumable: the first download walks back from the newest play
 * and remembers how far it got, so an interrupted one (no network, the app closed) goes on from there; once it reaches the beginning an update only asks for what is newer.
 * Plays are stored once (the same moment, album and track is the same play), so asking again for a stretch is harmless.
 */
class LastfmSync(
    private val dao: LastfmDao,
    private val source: LastfmSource,
    private val now: () -> Long = { System.currentTimeMillis() },
    /** How long to wait before believing that a request with nothing new is the end of the history (tests don't wait). */
    private val barrenRetryMs: Long = 1_500,
) {
    val hasKey: Boolean get() = source.hasKey

    /** Whether the first download is over for [user]: only then is an update small enough to run by itself. */
    suspend fun isComplete(user: String): Boolean = sameUser(dao.state(USER), user) && dao.state(COMPLETE) == "1"

    /** The newest play seen when the first download ended: what was played before is "history", what came later is asked about album by album. */
    suspend fun baselineAt(): Long? = dao.state(BASELINE)?.toLongOrNull()

    /** Downloads what is missing for [user]; throws [LastfmException] when Last.fm can't be reached (what was stored stays, the next run goes on). */
    suspend fun sync(user: String, onProgress: (LastfmProgress) -> Unit = {}): LastfmRun {
        if (!sameUser(dao.state(USER), user)) {
            // Another account: nothing of the old one is kept (what was learnt about album lengths stays: it is true for everybody).
            dao.clearHistory()
            dao.setState(LastfmStateEntity(USER, user))
        }
        val complete = dao.state(COMPLETE) == "1"
        val added = if (complete) walk(user, from = dao.newestAt(), onProgress = onProgress)
        else walk(user, from = null, startAt = dao.oldestAt(), onProgress = onProgress)
        // An empty answer is no history (an account with no plays, a profile Last.fm answered nothing for): there is nothing to call complete.
        if (!complete && dao.count() > 0) {
            dao.setState(LastfmStateEntity(COMPLETE, "1"))
            dao.newestAt()?.let { dao.setState(LastfmStateEntity(BASELINE, it.toString())) }
        }
        dao.setState(LastfmStateEntity(LAST_RUN, now().toString()))
        return LastfmRun(added, complete = true)
    }

    /**
     * Pages back from [startAt] (or the newest play) until a request brings nothing new. `to` is inclusive, so the oldest play of a page comes again on the next one:
     * the stored plays are ignored. The end is never read from the size of a page or from the total Last.fm gives (both are wrong now and then: a short page in the middle
     * of the history, a total that counts plays no page returns, 41 of them in the owned history): after a request with nothing new the same one is asked once more,
     * and only two in a row end the walk. Believing the first would leave the history cut and marked complete.
     */
    private suspend fun walk(user: String, from: Long?, startAt: Long? = null, onProgress: (LastfmProgress) -> Unit): Int {
        val albums = HashMap<Pair<String, String>, Long>()
        val covered = HashSet<Long>()
        var barren = 0
        var cursor = startAt
        var added = 0
        var total: Int? = null
        // A download that goes on counts what it already has, so the bar keeps moving forward instead of starting again from zero.
        val already = if (from == null) dao.count() else 0
        while (true) {
            coroutineContext.ensureActive()
            // Another account was set while this ran: stop, what is stored must not mix two users. Looked at before asking and again before writing the answer
            // (the request takes a second or two, long enough for the user to be changed meanwhile).
            ensureSameUser(user)
            val page = source.recent(user, to = cursor, from = from)
            ensureSameUser(user)
            if (total == null) total = page.total
            val fresh = if (page.plays.isEmpty()) 0 else store(page.plays, albums, covered)
            added += fresh
            if (fresh > 0) {
                barren = 0
                onProgress(LastfmProgress(already + added, total?.plus(already)))
                cursor = page.plays.minOf { it.at }
                continue
            }
            if (++barren >= 2) break
            if (barrenRetryMs > 0) delay(barrenRetryMs)
        }
        return added
    }

    private suspend fun store(plays: List<LastfmPlay>, albums: MutableMap<Pair<String, String>, Long>, covered: MutableSet<Long>): Int {
        val rows = plays.map { play ->
            val key = LastfmNames.artistKey(play.artist) to LastfmNames.albumName(play.album)
            val id = albums.getOrPut(key) {
                val inserted = dao.insertAlbum(LastfmAlbumEntity(artist = play.artist, album = play.album, artistKey = key.first, albumKey = key.second))
                if (inserted > 0) inserted else checkNotNull(dao.albumId(key.first, key.second))
            }
            // One write per album and run, not one per play: a play of a known album is tens of thousands of writes, each its own commit on the disk.
            if (play.cover != null && covered.add(id)) dao.setCover(id, play.cover)
            LastfmScrobbleEntity(play.at, id, play.track)
        }
        return dao.insertScrobbles(rows).count { it >= 0 }
    }

    /**
     * Asks Last.fm how long each of [albums] (by id) is, at most [limit] of them, and stores the answer (also "not known", so it is not asked again).
     * Stops quietly when Last.fm is busy or can't be reached: the rest waits for the next run. Returns how many were settled.
     */
    suspend fun learnLengths(albums: List<LastfmAlbumEntity>, limit: Int, onProgress: (LastfmProgress) -> Unit = {}): Int {
        var settled = 0
        for (album in albums.take(limit)) {
            coroutineContext.ensureActive()
            val info = try {
                source.albumInfo(album.artist, album.album)
            } catch (e: LastfmException) {
                if (e.reason == LastfmException.Reason.Busy || e.reason == LastfmException.Reason.Network) break
                throw e
            }
            dao.setInfo(album.id, info?.trackCount, info?.seconds, info?.cover, now())
            settled++
            onProgress(LastfmProgress(settled, minOf(limit, albums.size)))
        }
        return settled
    }

    private suspend fun ensureSameUser(user: String) {
        if (!sameUser(dao.state(USER), user)) throw CancellationException("the Last.fm user changed")
    }

    /** Last.fm user names do not tell upper from lower case: "SomeUser1990" is "someuser1990". */
    private fun sameUser(stored: String?, user: String) = stored != null && stored.equals(user, ignoreCase = true)

    companion object {
        const val USER = "user"
        const val COMPLETE = "complete"
        const val BASELINE = "baselineAt"
        const val LAST_RUN = "lastRunAt"
        const val LAST_ERROR = "lastError"
    }
}
