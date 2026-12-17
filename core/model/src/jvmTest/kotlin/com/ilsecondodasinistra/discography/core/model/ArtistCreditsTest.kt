package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistCreditsTest {
    private fun record(id: Long) = RecordSummary(
        key = "$id", releaseId = id, title = "T$id", artist = "A", year = 2000, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
        styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "",
    )

    private fun appearance(id: Long, main: Boolean = false, vararg roles: String) = ArtistAppearance(record(id), main, roles.toList())

    @Test
    fun baseRoleDropsTheBracketedDetail() {
        assertEquals("Drums", CreditedPeople.baseRole("Drums [Acoustic And Electric Drums]"))
        assertEquals("Lyrics By", CreditedPeople.baseRole("Lyrics By [Words]"))
        assertEquals("Guitar", CreditedPeople.baseRole("Guitar"))
    }

    @Test
    fun rolesAreGroupedByBaseRoleAndCountedOncePerRecord() {
        val stats = artistRoleStats(
            listOf(
                appearance(1, main = true),
                appearance(2, false, "Guitar [Electric]", "Guitar", "Vocals, Producer"),
                appearance(3, false, "Guitar"),
                appearance(4, true, "Producer"),
            ),
        )
        // On equal counts the main artist role comes first, then the roles by name.
        assertEquals(listOf("" to 2, "Guitar" to 2, "Producer" to 2, "Vocals" to 1), stats.map { it.role to it.records.size })
        assertEquals(listOf("1", "4"), stats.single { it.role == "" }.records.map { it.key })
    }

    private fun link(release: Long, person: Long, name: String, role: String = "", main: Boolean = role.isEmpty()) =
        SeparationLink(release, person, name, role, main)

    @Test
    fun collaboratorsAreMainArtistsPlayersAndProducersOnTheSameReleases() {
        val links = listOf(
            link(1, 1, "Fripp", "Guitar"), link(1, 2, "King Crimson"), link(1, 3, "Bruford", "Drums"), link(1, 4, "Ludwig", "Mastered By"),
            link(2, 1, "Fripp"), link(2, 3, "Bruford", "Drums"), link(2, 5, "Eno", "Producer"),
            link(3, 6, "Other", "Bass"), link(3, 7, "Band"),
        )
        val collaborators = collaboratorsOf(1, links)
        assertEquals(listOf("Bruford" to 2, "Eno" to 1, "King Crimson" to 1), collaborators.map { it.name to it.releaseIds.size })
    }

    @Test
    fun noCollaboratorsForSomeoneNotInTheCredits() {
        assertEquals(emptyList<Collaborator>(), collaboratorsOf(99, listOf(link(1, 1, "A"))))
    }
}
