package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.backup.BackupQuizAnswer
import com.ilsecondodasinistra.discography.core.data.backup.BackupQuizQuestion
import com.ilsecondodasinistra.discography.core.data.backup.toBackup
import com.ilsecondodasinistra.discography.core.data.backup.toModel
import com.ilsecondodasinistra.discography.core.database.QuizAnswerDao
import com.ilsecondodasinistra.discography.core.database.QuizAnswerEntity
import com.ilsecondodasinistra.discography.core.model.QuizAnswer
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/**
 * The quiz history: every question answered, with what was picked. User data (added.db, in backups); the question is kept whole
 * (as JSON) so it can be shown again. An answer the app can't read any more (a type from a newer version) is skipped, not lost.
 * Only the latest [HISTORY_LIMIT] answers are kept: the history and its statistics are about recent form, and a file or a backup stays small.
 */
class QuizRepository internal constructor(private val dao: QuizAnswerDao) {
    /** Every answer, the latest first. */
    fun observe(): Flow<List<QuizAnswer>> = dao.observeAll().map { rows -> rows.mapNotNull { it.toModel() } }

    /** Keys of the latest questions: the next ones avoid them. */
    suspend fun recentKeys(limit: Int = HISTORY_LIMIT): Set<String> = dao.recentKeys(limit).toSet()

    /** Saves the answer; a clash on the time (two answers in the same millisecond) moves it by one. */
    suspend fun record(question: QuizQuestion, chosen: Int, sessionStart: Long, askedAt: Long = System.currentTimeMillis()): QuizAnswer {
        var at = askedAt
        while (true) {
            val id = dao.insert(entity(at, sessionStart, question, chosen))
            if (id != -1L) {
                dao.trim(HISTORY_LIMIT)
                return QuizAnswer(id, at, sessionStart, question, chosen)
            }
            at++
        }
    }

    /** The whole history, oldest first, for a `.discography` file. */
    suspend fun backup(): List<BackupQuizAnswer> = dao.all().mapNotNull { row ->
        row.toModel()?.let { BackupQuizAnswer(it.askedAt, it.sessionStart, it.chosen, it.question.toBackup()) }
    }

    /** "Unisci" adds the answers that aren't there yet (same time = same answer); "Sostituisci" swaps the whole history. */
    suspend fun restore(items: List<BackupQuizAnswer>, replace: Boolean) {
        val rows = items.mapNotNull { item -> item.question.toModel()?.let { entity(item.askedAt, item.sessionStart, it, item.chosen) } }
        if (replace) dao.replaceAll(rows) else dao.insertAll(rows)
        dao.trim(HISTORY_LIMIT)
    }

    /** Folder sync: adds the answers that aren't here; returns the times of the ones this version can't read (a type from a newer one), left alone. */
    internal suspend fun applySync(items: List<BackupQuizAnswer>): Set<Long> {
        val readable = items.mapNotNull { item -> item.question.toModel()?.let { item to it } }
        dao.insertAll(readable.map { (item, question) -> entity(item.askedAt, item.sessionStart, question, item.chosen) })
        dao.trim(HISTORY_LIMIT)
        return items.mapTo(HashSet()) { it.askedAt } - readable.mapTo(HashSet()) { it.first.askedAt }
    }

    internal suspend fun deleteSync(askedAt: Collection<Long>) = askedAt.forEach { dao.deleteAt(it) }

    private fun entity(askedAt: Long, sessionStart: Long, question: QuizQuestion, chosen: Int) = QuizAnswerEntity(
        askedAt = askedAt,
        sessionStart = sessionStart,
        type = question.type.name,
        questionKey = question.key,
        questionJson = json.encodeToString(BackupQuizQuestion.serializer(), question.toBackup()),
        chosen = chosen,
        correct = chosen == question.correctIndex,
    )

    private fun QuizAnswerEntity.toModel(): QuizAnswer? {
        val question = runCatching { json.decodeFromString(BackupQuizQuestion.serializer(), questionJson) }.getOrNull()?.toModel() ?: return null
        return QuizAnswer(id, askedAt, sessionStart, question, chosen)
    }

    companion object {
        /** How many answers the history keeps (the latest ones). */
        const val HISTORY_LIMIT = 100

        /** The next questions avoid all the ones still in the history. */
        private const val RECENT = HISTORY_LIMIT
        private val json = Json { ignoreUnknownKeys = true }
    }
}
