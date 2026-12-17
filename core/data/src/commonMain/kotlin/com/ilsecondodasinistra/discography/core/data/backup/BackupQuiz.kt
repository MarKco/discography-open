package com.ilsecondodasinistra.discography.core.data.backup

import com.ilsecondodasinistra.discography.core.model.QuizCrop
import com.ilsecondodasinistra.discography.core.model.QuizItem
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import com.ilsecondodasinistra.discography.core.model.QuizRef
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.model.RecordImage
import kotlinx.serialization.Serializable

/**
 * A quiz question answered, as a `.discography` file (version 6) and the `questionJson` column of added.db hold it: the whole question, so the
 * history can show it again. Times are epoch millis; [chosen] is the index of the option picked (the rank of the order for an ordering question).
 */
@Serializable
data class BackupQuizAnswer(
    val askedAt: Long,
    val sessionStart: Long,
    val chosen: Int,
    val question: BackupQuizQuestion,
)

@Serializable
data class BackupQuizQuestion(
    /** A [QuizType] name. */
    val type: String,
    val variant: String = "",
    val prompt: List<BackupQuizItem> = emptyList(),
    val options: List<BackupQuizItem> = emptyList(),
    val correct: Int,
    val difficulty: Int = 1,
)

@Serializable
data class BackupQuizItem(
    val text: String,
    val secondary: String = "",
    val cover: BackupQuizCover? = null,
    /** `r:<copy key>` for a record, `a:<artist id>` for an artist. */
    val ref: String? = null,
    val reveal: String = "",
    val crop: BackupQuizCrop? = null,
)

@Serializable
data class BackupQuizCrop(val left: Float, val top: Float, val size: Float)

@Serializable
data class BackupQuizCover(val path: String, val thumbPath: String, val width: Int, val height: Int)

internal fun QuizQuestion.toBackup() = BackupQuizQuestion(type.name, variant, prompt.map { it.toBackup() }, options.map { it.toBackup() }, correctIndex, difficulty)

private fun QuizItem.toBackup() = BackupQuizItem(
    text = text,
    secondary = secondary,
    cover = cover?.let { BackupQuizCover(it.path, it.thumbPath, it.width, it.height) },
    ref = when (val target = ref) {
        is QuizRef.Record -> "r:${target.key}"
        is QuizRef.Artist -> "a:${target.id}"
        null -> null
    },
    reveal = reveal,
    crop = crop?.let { BackupQuizCrop(it.left, it.top, it.size) },
)

/** The question, or null when it can't be read (a type a newer version made, a correct index out of range). */
internal fun BackupQuizQuestion.toModel(): QuizQuestion? {
    val kind = QuizType.entries.firstOrNull { it.name == type } ?: return null
    // The constructor refuses a correct answer that is not one of the question's choices.
    return runCatching { QuizQuestion(kind, variant, prompt.map { it.toModel() }, options.map { it.toModel() }, correct, difficulty) }.getOrNull()
}

private fun BackupQuizItem.toModel() = QuizItem(
    text = text,
    secondary = secondary,
    cover = cover?.let { RecordImage(it.path, it.thumbPath, it.width, it.height) },
    ref = when {
        ref == null -> null
        ref.startsWith("r:") -> QuizRef.Record(ref.removePrefix("r:"))
        ref.startsWith("a:") -> ref.removePrefix("a:").toLongOrNull()?.let { QuizRef.Artist(it) }
        else -> null
    },
    reveal = reveal,
    crop = crop?.let { QuizCrop(it.left, it.top, it.size) },
)
