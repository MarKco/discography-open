package com.ilsecondodasinistra.discography.core.data.backup

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.model.QuizCrop
import com.ilsecondodasinistra.discography.core.model.QuizItem
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import com.ilsecondodasinistra.discography.core.model.QuizRef
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.model.QuizVariant
import com.ilsecondodasinistra.discography.core.model.RecordImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupQuizTest {
    private val question = QuizQuestion(
        type = QuizType.CommonMusician,
        variant = QuizVariant.NONE,
        prompt = listOf(QuizItem("Album A", "Artist A", RecordImage("p", "t", 600, 590), QuizRef.Record("12-2"), "Guitar", QuizCrop(0.2f, 0.3f, 0.42f))),
        options = listOf(
            QuizItem("Someone", ref = QuizRef.Artist(4242)),
            QuizItem("Nobody", ref = null, reveal = "x"),
        ),
        correctIndex = 1,
        difficulty = 2,
    )

    @Test
    fun `a question survives the trip to the file format and back`() {
        assertEquals(question, question.toBackup().toModel())
    }

    @Test
    fun `an ordering question keeps an answer that is the rank of an order`() {
        val ordering = QuizQuestion(
            QuizType.Ordering, QuizVariant.EARLIER, emptyList(),
            (1..4).map { QuizItem("R$it", reveal = "197$it") }, correctIndex = 17, difficulty = 2,
        )
        assertEquals(ordering, ordering.toBackup().toModel())
        assertNull(ordering.toBackup().copy(correct = 24).toModel())
    }

    @Test
    fun `a question of a type this version does not know is skipped`() {
        assertNull(question.toBackup().copy(type = "SomethingNewer").toModel())
    }

    @Test
    fun `a correct index outside the options is skipped`() {
        assertNull(question.toBackup().copy(correct = 5).toModel())
    }

    @Test
    fun `a reference this version cannot read becomes no reference`() {
        val odd = question.toBackup().copy(options = listOf(BackupQuizItem("x", ref = "z:1"), BackupQuizItem("y", ref = "a:notanumber")))
        assertEquals(listOf(null, null), odd.toModel().orFail().options.map { it.ref })
    }
}
