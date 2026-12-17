package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * A quiz question as the user answered it. User data (added.db, in backups). [questionJson] is the whole question (type, wording variant,
 * records and options), so the history can show it again; [questionKey] tells whether the same question was asked recently,
 * [type] and [correct] only exist to query without decoding. [sessionStart] groups the answers of one round; [askedAt] (epoch millis) is unique.
 */
@Entity(tableName = "quiz_answers", indices = [Index(value = ["askedAt"], unique = true)])
data class QuizAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val askedAt: Long,
    val sessionStart: Long,
    val type: String,
    val questionKey: String,
    val questionJson: String,
    /** Index of the option the user picked. */
    val chosen: Int,
    val correct: Boolean,
)

@Dao
interface QuizAnswerDao {
    @Query("SELECT * FROM quiz_answers ORDER BY askedAt DESC")
    fun observeAll(): Flow<List<QuizAnswerEntity>>

    @Query("SELECT * FROM quiz_answers ORDER BY askedAt ASC")
    suspend fun all(): List<QuizAnswerEntity>

    /** Keys of the latest [limit] questions, newest first. */
    @Query("SELECT questionKey FROM quiz_answers ORDER BY askedAt DESC LIMIT :limit")
    suspend fun recentKeys(limit: Int): List<String>

    /** Returns the row id, or -1 when an answer with the same time already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(answer: QuizAnswerEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(answers: List<QuizAnswerEntity>): List<Long>

    /** Folder sync: an answer is identified across devices by its time. */
    @Query("DELETE FROM quiz_answers WHERE askedAt = :askedAt")
    suspend fun deleteAt(askedAt: Long)

    @Query("DELETE FROM quiz_answers")
    suspend fun deleteAll()

    /** Keeps the latest [keep] answers (by time) and deletes the older ones. */
    @Query("DELETE FROM quiz_answers WHERE id NOT IN (SELECT id FROM quiz_answers ORDER BY askedAt DESC LIMIT :keep)")
    suspend fun trim(keep: Int)

    /** "Sostituisci": one transaction, so a kill halfway can't leave the history empty. */
    @Transaction
    suspend fun replaceAll(answers: List<QuizAnswerEntity>) {
        deleteAll()
        insertAll(answers)
    }
}
