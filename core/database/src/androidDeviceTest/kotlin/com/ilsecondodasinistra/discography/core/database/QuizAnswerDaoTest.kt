package com.ilsecondodasinistra.discography.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuizAnswerDaoTest {
    private lateinit var db: UserCatalogDatabase
    private val dao get() = db.quizAnswerDao()

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, UserCatalogDatabase::class.java).build()
    }

    @After
    fun close() = db.close()

    private fun answer(at: Long) = QuizAnswerEntity(askedAt = at, sessionStart = 0, type = "WhichFirst", questionKey = "k$at", questionJson = "{}", chosen = 0, correct = true)

    @Test
    fun trimKeepsTheLatestAnswers() = runBlocking {
        dao.insertAll((1L..120L).map(::answer))
        dao.trim(100)
        val left = dao.all().map { it.askedAt }
        assertEquals(100, left.size)
        assertEquals(21L, left.first())
        assertEquals(120L, left.last())
    }

    @Test
    fun trimLeavesAShortHistoryAlone() = runBlocking {
        dao.insertAll((1L..5L).map(::answer))
        dao.trim(100)
        assertEquals(5, dao.all().size)
    }

    @Test
    fun anAnswerAtTheSameTimeIsNotInsertedTwice() = runBlocking {
        assertTrue(dao.insert(answer(7)) > 0)
        assertEquals(-1L, dao.insert(answer(7)))
    }

    @Test
    fun replaceAllSwapsTheHistory() = runBlocking {
        dao.insertAll((1L..3L).map(::answer))
        dao.replaceAll(listOf(answer(50), answer(60)))
        assertEquals(listOf(50L, 60L), dao.all().map { it.askedAt })
    }
}
