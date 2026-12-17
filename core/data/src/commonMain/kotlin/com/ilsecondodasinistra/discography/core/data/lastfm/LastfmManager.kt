package com.ilsecondodasinistra.discography.core.data.lastfm

import com.ilsecondodasinistra.discography.core.model.lastfmActive
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.database.LastfmDao
import com.ilsecondodasinistra.discography.core.database.LastfmLogEntity
import com.ilsecondodasinistra.discography.core.database.LastfmStateEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex

enum class LastfmPhase { Idle, Downloading, Learning }

/** Why the last update did not finish. [Busy] and [Network] are worth another try, the others need the user. */
enum class LastfmProblem { NoKey, NoUser, Network, Busy }

/** What the settings row and the notification show. [progress] is of the run going on; [plays] is how many plays are stored. */
data class LastfmStatus(
    val phase: LastfmPhase = LastfmPhase.Idle,
    val progress: LastfmProgress? = null,
    val plays: Int = 0,
    /** The first download is over. */
    val complete: Boolean = false,
    val lastRunAt: Long? = null,
    val problem: LastfmProblem? = null,
    /** The Last.fm user the stored history belongs to (null = none stored). */
    val user: String? = null,
) {
    val running: Boolean get() = phase != LastfmPhase.Idle

    /**
     * Whether [user] (the one set in Settings, maybe by another device through the sync) has no history here yet, so the first download is still to be asked for.
     * An update that is running, or a history that belongs to the same user (upper and lower case are the same), is not that.
     */
    fun hasHistoryOf(user: String): Boolean = complete && this.user.equals(user, ignoreCase = true)

    fun needsDownload(user: String): Boolean = user.isNotBlank() && !running && !hasHistoryOf(user)
}

/** One line of the update log (see [LastfmManager.logEntries]); [kind] and [result] are the `LastfmManager.LOG_*` codes, [detail] the reason (a code, then `|` and the exception's text). */
data class LastfmLogEntry(
    val id: Long,
    val at: Long,
    val kind: String,
    val result: String,
    val durationMs: Long,
    val added: Int,
    val learned: Int,
    val attempt: Int,
    val detail: String?,
)

sealed interface LastfmOutcome {
    /** [added] plays stored, [learned] albums whose length was asked. */
    data class Done(val added: Int, val learned: Int) : LastfmOutcome
    /** Nothing to do: no user, a run already going on, or an automatic update before the first download. */
    data object Skipped : LastfmOutcome
    data class Failed(val problem: LastfmProblem) : LastfmOutcome
}

/**
 * One update of the Last.fm history at a time: download what is new, then ask the length of a few albums, then recompute the statistics.
 * [update] is what the background job (Android WorkManager, desktop coroutine) and the Settings button run.
 */
class LastfmManager(
    private val dao: LastfmDao,
    private val sync: LastfmSync,
    private val stats: LastfmStats,
    private val prefs: UserPreferencesRepository,
) {
    private val gate = Mutex()
    private val running = MutableStateFlow(LastfmPhase.Idle to (null as LastfmProgress?))

    val hasKey: Boolean get() = sync.hasKey

    val status: Flow<LastfmStatus> = combine(
        running, dao.observeCount(), combine(dao.observeState(LastfmSync.USER), dao.observeState(LastfmSync.COMPLETE), ::Pair),
        dao.observeState(LastfmSync.LAST_RUN), dao.observeState(LastfmSync.LAST_ERROR),
    ) { run, plays, (user, complete), lastRun, error ->
        LastfmStatus(run.first, run.second, plays, complete == "1", lastRun?.toLongOrNull(), error?.let { runCatching { LastfmProblem.valueOf(it) }.getOrNull() }, user)
    }

    /** Whether the first download of the user in the settings is over (an automatic update only runs after it). */
    suspend fun isReady(): Boolean {
        val p = prefs.preferences.first()
        return p.lastfmActive && sync.isComplete(p.lastfmUser)
    }

    /** Computes the statistics now (they take a few seconds), so the page that shows them finds them ready. */
    suspend fun warmUp() { stats.load() }

    /** Whether the last update ended more than [afterMs] ago (or never). */
    suspend fun isStale(afterMs: Long, now: Long = System.currentTimeMillis()): Boolean =
        (dao.state(LastfmSync.LAST_RUN)?.toLongOrNull() ?: 0L) + afterMs < now

    /**
     * Runs an update. [manual] = the user asked: it also does the first download. An automatic one only goes on after that (the first download is long and shows
     * a notification: it is never started behind the user's back). [attempt] = which try of the job this is (0 = the first), only for the log.
     * Every run, skipped or not, leaves a line in the log ([log]).
     */
    suspend fun update(manual: Boolean, learnLimit: Int = LEARN_LIMIT, attempt: Int = 0): LastfmOutcome {
        val startedAt = System.currentTimeMillis()
        val p = prefs.preferences.first()
        // Switched off in Settings (the Last.fm API needs a Pro account): nothing runs and nothing is logged.
        if (!p.lastfmEnabled) return LastfmOutcome.Skipped
        val user = p.lastfmUser.trim()
        var kind = if (manual) LOG_MANUAL else LOG_AUTO
        suspend fun note(result: String, added: Int = 0, learned: Int = 0, detail: String? = null) =
            log(LastfmLogEntity(at = startedAt, kind = kind, result = result, durationMs = System.currentTimeMillis() - startedAt, added = added, learned = learned, attempt = attempt, detail = detail))
        if (user.isEmpty()) return LastfmOutcome.Skipped.also { note(LOG_SKIPPED, detail = SKIP_NO_USER) }
        if (!gate.tryLock()) return LastfmOutcome.Skipped.also { note(LOG_SKIPPED, detail = SKIP_RUNNING) }
        try {
            if (!sync.hasKey) return fail(LastfmProblem.NoKey).also { note(LOG_FAILED, detail = LastfmProblem.NoKey.name) }
            val wasComplete = sync.isComplete(user)
            if (!manual && !wasComplete) return LastfmOutcome.Skipped.also { note(LOG_SKIPPED, detail = SKIP_BEFORE_FIRST) }
            if (!wasComplete) kind = LOG_FIRST
            return try {
                running.value = LastfmPhase.Downloading to null
                val run = sync.sync(user) { running.value = LastfmPhase.Downloading to it }
                // The statistics are read again with the new plays first: the albums worth asking about are chosen on them, not on the ones from before this run.
                if (run.added > 0 || stats.data.value == null) stats.refresh()
                // The first download ends with its own baseline: nothing was played after it, so there is nothing to ask yet.
                var learned = 0
                if (wasComplete) {
                    running.value = LastfmPhase.Learning to null
                    learned = sync.learnLengths(stats.albumsToLearn(sync.baselineAt()), learnLimit) { running.value = LastfmPhase.Learning to it }
                    if (learned > 0) stats.refresh()
                }
                dao.clearState(LastfmSync.LAST_ERROR)
                note(LOG_DONE, added = run.added, learned = learned)
                LastfmOutcome.Done(run.added, learned)
            } catch (e: LastfmException) {
                val problem = when (e.reason) {
                    LastfmException.Reason.NoKey -> LastfmProblem.NoKey
                    LastfmException.Reason.NoUser -> LastfmProblem.NoUser
                    LastfmException.Reason.Busy, LastfmException.Reason.Server -> LastfmProblem.Busy
                    LastfmException.Reason.Network -> LastfmProblem.Network
                }
                note(LOG_FAILED, detail = detailOf(problem.name, e))
                fail(problem)
            } catch (e: CancellationException) {
                // Cancelled from the notification or by the system: the line says so, and what was stored stays.
                withContext(NonCancellable) { note(LOG_FAILED, detail = CANCELLED) }
                throw e
            } catch (e: Exception) {
                // Anything else (a database error…) is told too, so the row in Settings says that the update failed instead of staying as it was.
                note(LOG_FAILED, detail = detailOf(LastfmProblem.Busy.name, e))
                fail(LastfmProblem.Busy)
            }
        } finally {
            running.value = LastfmPhase.Idle to null
            gate.unlock()
        }
    }

    /** The log, newest first. */
    val logEntries: Flow<List<LastfmLogEntry>> get() = dao.observeLog().map { list ->
        list.map { LastfmLogEntry(it.id, it.at, it.kind, it.result, it.durationMs, it.added, it.learned, it.attempt, it.detail) }
    }

    suspend fun clearLog() = dao.clearLog()

    /** Writes a line and drops the ones older than [LOG_DAYS] days. A problem with the log itself must never break the update. */
    private suspend fun log(entry: LastfmLogEntity) {
        try {
            dao.insertLog(entry)
            dao.pruneLog(System.currentTimeMillis() - LOG_DAYS * 24 * 60 * 60_000L)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    /** `<problem>|<exception>: <message>`, then the causes: for an HTTP error the message holds the status, the request (key hidden) and the start of the answer. */
    private fun detailOf(problem: String, e: Exception): String {
        val causes = generateSequence(e.cause) { it.cause }.take(4).joinToString("") { "\nCaused by ${it::class.simpleName}: ${it.message.orEmpty()}" }
        return "$problem|${e::class.simpleName}: ${e.message.orEmpty()}$causes".take(DETAIL_MAX)
    }

    /** Forgets the downloaded history (the Settings button, or another user was set). */
    suspend fun clear() {
        dao.clearHistory()
        stats.refresh()
    }

    private suspend fun fail(problem: LastfmProblem): LastfmOutcome {
        dao.setState(LastfmStateEntity(LastfmSync.LAST_ERROR, problem.name))
        return LastfmOutcome.Failed(problem)
    }

    companion object {
        /** Albums asked about per update: a few, so an update stays short. */
        const val LEARN_LIMIT = 40

        /** The log keeps this many days. */
        const val LOG_DAYS = 10L
        private const val DETAIL_MAX = 2500

        const val LOG_FIRST = "FIRST"
        const val LOG_MANUAL = "MANUAL"
        const val LOG_AUTO = "AUTO"
        const val LOG_DONE = "DONE"
        const val LOG_SKIPPED = "SKIPPED"
        const val LOG_FAILED = "FAILED"
        const val SKIP_NO_USER = "NO_USER"
        const val SKIP_RUNNING = "RUNNING"
        const val SKIP_BEFORE_FIRST = "BEFORE_FIRST"
        const val CANCELLED = "CANCELLED"
    }
}
