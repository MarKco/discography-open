package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditedPeopleTest {
    private fun link(release: Long, person: Long, name: String, role: String = "", main: Boolean = role.isEmpty()) =
        SeparationLink(release, person, name, role, main)

    private val links = listOf(
        link(1, 10, "Zappa"), link(1, 20, "Vai", "Guitar"), link(1, 30, "Sleeve Guy", "Design"),
        link(2, 20, "Vai"), link(2, 10, "Zappa", "Guitar"), link(2, 40, "Producer Pete", "Producer"),
        link(3, 10, "Zappa"), link(3, 10, "Zappa", "Producer"), link(3, 50, "Zappa (2)", "Bass"),
        link(4, 194, "Various"), link(4, 0, "No id", "Bass"), link(4, 60, "Various Artists", "Bass"),
    )

    private val players = CreditedFilter(CreditedKind.Players)
    private val playersWithMain = CreditedFilter(CreditedKind.Players, includeMain = true)
    private val others = CreditedFilter(CreditedKind.Others)

    private fun names(filter: CreditedFilter) = CreditedPeople.of(links, filter).map { it.name }.sorted()

    @Test
    fun mainArtistsDoNotCountOnTheirOwnReleasesButDoOnOthers() {
        val zappa = CreditedPeople.of(links, players).single { it.id == 10L }
        // Main on 1 and 3 (also producer on 3), guitar on 2: only 2 counts.
        assertEquals(setOf(2L), zappa.releaseIds)
        assertEquals(listOf("Guitar"), zappa.roles)
    }

    @Test
    fun includingMainArtistsCountsEveryRelease() {
        val zappa = CreditedPeople.of(links, playersWithMain).single { it.id == 10L }
        assertEquals(setOf(1L, 2L, 3L), zappa.releaseIds)
        // Main (releases 1 and 3) first, then the two single-release roles by name.
        assertEquals(listOf("", "Guitar", "Producer"), zappa.roles)
    }

    @Test
    fun playersAndOthersSplitTheRoles() {
        assertTrue("Sleeve Guy" !in names(players))
        assertTrue("Producer Pete" in names(players))
        assertEquals(listOf("Sleeve Guy"), names(others))
    }

    @Test
    fun aPersonWithBothKindsOfRoleIsInBothRankingsForTheirOwnReleases() {
        val mixed = listOf(
            link(1, 7, "Eno", "Producer"), link(1, 7, "Eno", "Mixed By"),
            link(2, 7, "Eno", "Mixed By"), link(3, 7, "Eno", "Keyboards"),
        )
        val asPlayer = CreditedPeople.of(mixed, players).single()
        val asOther = CreditedPeople.of(mixed, others).single()
        assertEquals(setOf(1L, 3L), asPlayer.releaseIds)
        assertEquals(setOf(1L, 2L), asOther.releaseIds)
        assertEquals(listOf("Mixed By"), asOther.roles)
    }

    @Test
    fun severalRolesInOneCreditAreSplitAtTheCommas() {
        val bono = listOf(link(1, 7, "Bono", "Vocals, Guitar, Lyrics By [Words]"), link(2, 7, "Bono", "Design [Cover, Sleeve]"))
        val asPlayer = CreditedPeople.of(bono, players).single()
        val asOther = CreditedPeople.of(bono, others).single()
        assertEquals(setOf(1L), asPlayer.releaseIds)
        assertEquals(listOf("Guitar", "Vocals"), asPlayer.roles)
        assertEquals(setOf(1L, 2L), asOther.releaseIds)
        assertEquals(listOf("Design [Cover, Sleeve]", "Lyrics By [Words]"), asOther.roles)
    }

    @Test
    fun excludingAuthorsDropsOnlyTheWritingRoles() {
        val waters = listOf(
            link(1, 7, "Waters", "Written-By"), link(1, 7, "Waters", "Sleeve [Design]"),
            link(2, 7, "Waters", "Lyrics By"), link(3, 7, "Waters", "Translated By"), link(4, 7, "Waters", "Composed By, Music By"),
        )
        val withAuthors = CreditedPeople.of(waters, others).single()
        val noAuthors = CreditedPeople.of(waters, CreditedFilter(CreditedKind.Others, excludeAuthors = true)).single()
        assertEquals(setOf(1L, 2L, 3L, 4L), withAuthors.releaseIds)
        // Translated By is not an author role; releases 2 and 4 only had writing credits.
        assertEquals(setOf(1L, 3L), noAuthors.releaseIds)
        assertEquals(listOf("Sleeve [Design]", "Translated By"), noAuthors.roles)
    }

    @Test
    fun excludingAuthorsLeavesPlayersAlone() {
        assertEquals(names(players), names(CreditedFilter(CreditedKind.Players, excludeAuthors = true)))
    }

    @Test
    fun othersNeverCountAMainArtistOnTheirOwnRelease() {
        val own = listOf(link(1, 10, "Zappa"), link(1, 10, "Zappa", "Written-By"), link(2, 10, "Zappa", "Written-By"), link(2, 99, "Other", "Design"))
        val zappa = CreditedPeople.of(own, others).single { it.id == 10L }
        assertEquals(setOf(2L), zappa.releaseIds)
    }

    @Test
    fun includeMainOnlyMattersForPlayers() {
        assertEquals(names(others), names(CreditedFilter(CreditedKind.Others, includeMain = true)))
    }

    @Test
    fun unknownVariousAndIdlessPeopleAreIgnored() {
        val ignored = CreditedPeople.of(links, playersWithMain).map { it.id }
        assertTrue(listOf(0L, 194L, 60L).none { it in ignored })
        assertTrue(CreditedPeople.of(links, others).none { it.id in listOf(0L, 194L, 60L) })
    }

    @Test
    fun discogsNumberSuffixIsDroppedFromNames() {
        val bass = CreditedPeople.of(links, playersWithMain).single { it.id == 50L }
        assertEquals("Zappa", bass.name)
    }

    /** The one-filter-at-a-time version the single pass replaced (2026-10-29): the reference it must match. */
    private fun referenceOf(links: List<SeparationLink>, filter: CreditedFilter): List<CreditedPerson> {
        val suffix = Regex("""\s*\(\d+\)$""")
        val players = filter.kind == CreditedKind.Players
        val includeMain = filter.includeMain && players
        val mainOn = if (includeMain) emptySet() else links.filter { it.isMain }.mapTo(HashSet()) { it.personId to it.releaseId }
        val releases = HashMap<Long, MutableSet<Long>>()
        val roles = HashMap<Long, HashMap<String, MutableSet<Long>>>()
        val names = HashMap<Long, HashMap<String, Int>>()
        fun add(link: SeparationLink, role: String) {
            releases.getOrPut(link.personId) { linkedSetOf() } += link.releaseId
            roles.getOrPut(link.personId) { HashMap() }.getOrPut(role) { linkedSetOf() } += link.releaseId
            names.getOrPut(link.personId) { HashMap() }.merge(link.name.replace(suffix, "").trim(), 1, Int::plus)
        }
        links.forEach { link ->
            if (link.personId <= 0 || link.personId in SeparationGraph.IGNORED || link.name.startsWith("Various")) return@forEach
            if ((link.personId to link.releaseId) in mainOn) return@forEach
            if (link.isMain) {
                if (players) add(link, "")
            } else {
                CreditedPeople.roleParts(link.role)
                    .filter {
                        (CreditRoles.isProducer(it) || CreditRoles.isMusician(it)) == players &&
                            !(filter.excludeAuthors && !players && CreditedPeople.isAuthorRole(it))
                    }
                    .forEach { add(link, it) }
            }
        }
        return releases.map { (id, releaseIds) ->
            CreditedPerson(
                id = id,
                name = names.getValue(id).entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).first().key,
                releaseIds = releaseIds,
                roles = roles.getValue(id).entries.sortedWith(compareByDescending<Map.Entry<String, Set<Long>>> { it.value.size }.thenBy { it.key }).map { it.key },
            )
        }
    }

    @Test
    fun allFiltersAtOnceGiveWhatTheOldOneFilterVersionGave() {
        val many = links + listOf(
            link(3, 70, "Roger Waters", "Bass, Vocals, Lyrics By, Producer"),
            link(3, 10, "Frank Zappa (2)", "Guitar [Lead], Written-By"),
            link(4, 70, "Roger Waters"),
            link(4, 71, "Hipgnosis", "Design, Photography By"),
        )
        val all = CreditedPeople.of(many, CreditedFilter.ALL)
        CreditedFilter.ALL.forEach { filter ->
            assertEquals(referenceOf(many, filter).sortedBy { it.id }, all.getValue(filter).sortedBy { it.id })
            assertEquals(referenceOf(many, filter).sortedBy { it.id }, CreditedPeople.of(many, filter).sortedBy { it.id })
        }
    }

    @Test
    fun allCombinationsAreFour() {
        assertEquals(4, CreditedFilter.ALL.toSet().size)
    }

    private fun record(id: Long) = RecordSummary(
        key = "$id", releaseId = id, title = "T$id", artist = "A", year = 2000, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
        styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "",
    )

    @Test
    fun rankingByListensCountsEachRecordOnceAndSkipsUnlistened() {
        val people = CreditedPeople.of(links, playersWithMain)
        val stats = listOf(RecordStat(record(1), 3f, 1.5f), RecordStat(record(2), 1f, 0.5f), RecordStat(record(3), 0f, 0f))
        val ranking = creditedStats(people, stats, StatsMeasure.Listens, limit = 3)
        // Zappa: 1 + 2 (+ 3 unlistened) = 4, with Vai (1, 2) = 4: tie by name; the producer is only on release 2.
        assertEquals(listOf("Vai", "Zappa", "Producer Pete"), ranking.map { it.person.name })
        assertEquals(listOf(4f, 4f, 1f), ranking.map { it.listens })
        assertEquals(listOf(1L, 2L), ranking.first().records.map { it.record.releaseId }.sorted())
        assertTrue(ranking.none { it.person.id == 50L })
    }

    @Test
    fun othersRankingUsesOnlyTheNonPlayingCredits() {
        val ranking = creditedStats(CreditedPeople.of(links, others), listOf(RecordStat(record(1), 2f, 1f)), StatsMeasure.Listens, limit = 5)
        assertEquals(listOf("Sleeve Guy"), ranking.map { it.person.name })
        assertEquals(listOf("Design"), ranking.single().person.roles)
    }

    @Test
    fun rankingCanFollowHoursAndStopsAtTheLimit() {
        // Vai is main on release 2, so only release 1 (9 h) counts for them; the designer is not a player.
        val people = CreditedPeople.of(links, players)
        val stats = listOf(RecordStat(record(1), 1f, 9f), RecordStat(record(2), 5f, 1f))
        val ranking = creditedStats(people, stats, StatsMeasure.Hours, limit = 1)
        assertEquals(1, ranking.size)
        assertEquals("Vai", ranking.single().person.name)
        assertEquals(9f, ranking.single().hours)
    }
}
