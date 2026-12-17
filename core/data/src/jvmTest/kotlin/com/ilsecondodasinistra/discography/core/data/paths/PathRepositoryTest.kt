package com.ilsecondodasinistra.discography.core.data.paths

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.database.JvmDatabases
import com.ilsecondodasinistra.discography.core.database.UserCatalogDatabase
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.PathFilter
import com.ilsecondodasinistra.discography.core.model.PathScope
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PathRepositoryTest {
    private val db: UserCatalogDatabase = JvmDatabases(Files.createTempDirectory("discography-paths").toFile()).userCatalog()
    private val repository = PathRepository(db.listeningPathDao())

    @After
    fun close() = db.close()

    private val filter = PathFilter(PathScope.Musicians, setOf(Nationality.Italian), setOf("Prog Rock", "Jazz"), 30)

    private fun path(createdAt: Long, ids: List<Long> = listOf(1, 2, 3)) = StoredPath(createdAt, createdAt, filter, ids, -1, active = true)

    @Test
    fun theRadarOrbitIsKeptWithThePathAndAnOldFilterReadsAsFull() = runBlocking {
        repository.save(StoredPath(200, 200, filter.copy(orbit = 250), listOf(1, 2, 3), -1, active = true))
        assertEquals(250, repository.active().orFail().filter.orbit)
        assertEquals(PathFilter.ORBIT_FULL, StoredFilter().toModel().orbit)
    }

    @Test
    fun aSavedPathComesBackWithItsRules() = runBlocking {
        repository.save(path(100))
        val back = repository.active().orFail()
        assertEquals(listOf(1L, 2L, 3L), back.releaseIds)
        assertEquals(filter, back.filter)
        assertEquals(-1, back.playedUpTo)
    }

    @Test
    fun onlyTheLastSavedPathIsActiveAndTheOthersStayInTheHistory() = runBlocking {
        repository.save(path(100))
        repository.save(path(200, listOf(9)))
        assertEquals(listOf(9L), repository.active().orFail().releaseIds)
        assertEquals(listOf(200L, 100L), repository.observeAll().first().map { it.createdAt })
        assertEquals(1, repository.observeAll().first().count { it.active })
    }

    @Test
    fun markingPlayedNeverGoesBack() = runBlocking {
        repository.save(path(100))
        repository.markPlayed(100, 2, now = 150)
        repository.markPlayed(100, 1, now = 160)
        assertEquals(2, repository.active().orFail().playedUpTo)
    }

    @Test
    fun deletingTheActivePathLeavesNone() = runBlocking {
        repository.save(path(100))
        repository.delete(100)
        assertNull(repository.active())
    }

    @Test
    fun theHistoryIsCapped() = runBlocking {
        (1..PathRepository.HISTORY_LIMIT + 5).forEach { repository.save(path(it.toLong())) }
        assertEquals(PathRepository.HISTORY_LIMIT, repository.observeAll().first().size)
    }

    @Test
    fun backupMergeKeepsTheNewerPathAndNeverStealsTheActiveOne() = runBlocking {
        repository.save(path(100))
        val file = repository.backup()
        repository.markPlayed(100, 2, now = 500)
        val other = file.first().copy(createdAt = 300, updatedAt = 300, active = true)
        repository.restore(file + other, replace = false)
        assertEquals(2, repository.active().orFail().playedUpTo)
        assertEquals(100L, repository.active().orFail().createdAt)
        assertEquals(setOf(100L, 300L), repository.observeAll().first().map { it.createdAt }.toSet())
    }

    @Test
    fun backupReplaceAppliesTheFile() = runBlocking {
        repository.save(path(100))
        val file = repository.backup()
        repository.save(path(200, listOf(9)))
        repository.restore(file, replace = true)
        assertEquals(listOf(100L), repository.observeAll().first().map { it.createdAt })
        assertEquals(100L, repository.active().orFail().createdAt)
    }

    @Test
    fun syncedPathsKeepTheLocalActiveFlag() = runBlocking {
        repository.save(path(100))
        val remote = repository.backup().first().copy(playedUpTo = 4, updatedAt = 900, active = false)
        repository.applySync(listOf(remote, remote.copy(createdAt = 50)))
        assertEquals(4, repository.active().orFail().playedUpTo)
        assertEquals(2, repository.observeAll().first().size)
        repository.deleteSync(listOf(50))
        assertEquals(1, repository.observeAll().first().size)
    }
}
