package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeparationGraphTest {
    private fun main(release: Long, id: Long, name: String = "P$id") = SeparationLink(release, id, name, "", true)
    private fun credit(release: Long, id: Long, role: String, name: String = "P$id") = SeparationLink(release, id, name, role, false)

    // 1 and 2 on release 10; 2 and 3 on release 20; 3 and 4 on release 30; 5 alone on release 40.
    private val links = listOf(
        main(10, 1), credit(10, 2, "Guitar"),
        main(20, 3), credit(20, 2, "Bass"),
        main(30, 3), credit(30, 4, "Producer"), credit(30, 6, "Design"),
        main(40, 5),
    )

    @Test
    fun peopleOnTheSameReleaseAreOneDegreeApart() {
        val result = SeparationGraph(links).find(1, 2).orFail()
        assertEquals(1, result.degrees)
        assertEquals(listOf(10L), result.shared)
        assertEquals(listOf(""), result.hops.single().fromRoles)
        assertEquals(listOf("Guitar"), result.hops.single().toRoles)
    }

    @Test
    fun theChainFollowsTheShortestPath() {
        val result = SeparationGraph(links).find(1, 4).orFail()
        assertEquals(3, result.degrees)
        assertEquals(listOf(1L, 2L, 3L, 4L), result.people.map { it.id })
        assertEquals(listOf(10L, 20L, 30L), result.hops.map { it.releaseId })
        assertEquals(emptyList<Long>(), result.shared)
    }

    @Test
    fun peopleWithNoChainAreNotConnected() {
        assertNull(SeparationGraph(links).find(1, 5))
    }

    @Test
    fun samePersonIsZeroDegrees() {
        val result = SeparationGraph(links).find(2, 2).orFail()
        assertEquals(0, result.degrees)
        assertEquals(listOf(10L, 20L), result.shared)
    }

    @Test
    fun hopCountsTheOtherSharedReleases() {
        val more = links + main(50, 1) + credit(50, 2, "Drums")
        val hop = SeparationGraph(more).find(1, 2).orFail().hops.single()
        assertEquals(1, hop.otherReleases)
    }

    @Test
    fun onlyMusiciansDropsTechnicalCreditsAndCanBreakTheChain() {
        val graph = SeparationGraph(links, onlyMusicians = true)
        assertNull(graph.find(1, 6))
        assertEquals(3, graph.find(1, 4).orFail().degrees)
        assertEquals(1, SeparationGraph(links).find(3, 6).orFail().degrees)
    }

    @Test
    fun onlyMusiciansKeepsAPersonWhoseJoinedRolesIncludeAPlayerRole() {
        // Discogs joins roles in one string: "Vocals, Written-By" is a singer who also wrote, not a writing credit.
        val joined = listOf(main(10, 1), credit(10, 7, "Vocals, Written-By"), main(50, 8), credit(50, 7, "Guitar, Mixed By"), credit(50, 9, "Mixed By, Design"))
        val graph = SeparationGraph(joined, onlyMusicians = true)
        assertEquals(2, graph.find(1, 8).orFail().degrees)
        assertNull(graph.find(1, 9))
    }

    @Test
    fun variousAndCreditsWithoutIdAreIgnored() {
        val noisy = links + main(10, 194, "Various") + main(40, 0, "Nobody") + main(20, 99, "Various Artists")
        val graph = SeparationGraph(noisy)
        assertNull(graph.find(1, 5))
        assertEquals(setOf(1L, 2L, 3L, 4L, 5L, 6L), graph.people.map { it.id }.toSet())
    }

    @Test
    fun peopleAreSortedByNameWithTheirReleaseCount() {
        val people = SeparationGraph(listOf(main(1, 2, "zeta"), main(1, 1, "Alfa"), main(2, 1, "Alfa"))).people
        assertEquals(listOf("Alfa" to 2, "zeta" to 1), people.map { it.name to it.releaseCount })
    }

    @Test
    fun suggestionsMatchWordPrefixesIgnoringAccentsAndRankByPresence() {
        val graph = SeparationGraph(
            listOf(
                main(1, 1, "Fabrizio De André"), main(2, 1, "Fabrizio De André"),
                main(1, 2, "Andrea Bocelli"), main(1, 3, "Franco Battiato"), main(1, 4, "André Previn"),
            ),
        )
        assertEquals(listOf(1L), graph.suggest("de andre").map { it.id })
        assertEquals(listOf(1L, 2L, 4L), graph.suggest("and").map { it.id }.sortedBy { if (it == 1L) 0 else it })
        assertEquals(1L, graph.suggest("and").first().id)
        assertEquals(emptyList<Long>(), graph.suggest("  "))
        assertEquals(emptyList<Long>(), graph.suggest("ndre"))
    }
}
