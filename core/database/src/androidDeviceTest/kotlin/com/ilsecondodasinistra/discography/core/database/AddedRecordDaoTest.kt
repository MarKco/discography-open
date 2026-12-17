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
class AddedRecordDaoTest {
    private lateinit var db: UserCatalogDatabase
    private lateinit var dao: AddedRecordDao

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, UserCatalogDatabase::class.java).build()
        dao = db.addedRecordDao()
    }

    @After
    fun close() = db.close()

    @Test
    fun updatesRewriteOnlyTheirColumn() = runBlocking {
        dao.insert(AddedRecordEntity("1", 1, """{"a":1}""", "[]", 5, imagesPending = true))
        dao.updateRecordJson("1", """{"a":2}""")
        dao.updateArtistsJson("1", """[1]""")
        val row = dao.all().single()
        assertEquals("""{"a":2}""", row.recordJson)
        assertEquals("[1]", row.artistsJson)
        assertEquals(5L, row.addedAt)
        assertTrue(row.imagesPending)
    }

    @Test
    fun aRemovedRecordIsNotBroughtBackByAnUpdate() = runBlocking {
        dao.insert(AddedRecordEntity("1", 1, "{}", "[]", 5))
        dao.delete("1")
        dao.updateRecordJson("1", """{"late":true}""")
        dao.updateArtistsJson("1", "[1]")
        assertTrue(dao.all().isEmpty())
    }

    @Test
    fun updateContentStoresImagesAndClearsPendingOnlyForAnExistingRow() = runBlocking {
        dao.insert(AddedRecordEntity("1", 1, "{}", "[]", 5, imagesPending = true))
        dao.updateContent("1", """{"images":1}""", "[2]", imagesPending = false)
        dao.updateContent("2", "{}", "[]", imagesPending = false)
        val row = dao.all().single()
        assertEquals("""{"images":1}""", row.recordJson)
        assertEquals("[2]", row.artistsJson)
        assertEquals(false, row.imagesPending)
        assertEquals(0, dao.pendingCount())
    }

    @Test
    fun givingUpImagesKeepsTheRest() = runBlocking {
        dao.insert(AddedRecordEntity("1", 1, """{"a":1}""", "[]", 5, imagesPending = true))
        dao.setImagesPending("1", false)
        dao.setImagesPending("9", false)
        val row = dao.all().single()
        assertEquals("""{"a":1}""", row.recordJson)
        assertEquals(false, row.imagesPending)
    }
}
