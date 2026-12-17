package com.ilsecondodasinistra.discography.core.model

/** What an artist did on the records of the collection: [role] is the base role ("" = main artist) and [records] the copies where they did it. */
data class RoleStat(val role: String, val records: List<RecordSummary>)

/**
 * The roles of an artist across their [appearances], most records first: the main artist role (empty string) and every credit role
 * with its detail dropped ("Drums [Acoustic]" is "Drums"); several roles in one credit count one each, a record counts once per role.
 */
fun artistRoleStats(appearances: List<ArtistAppearance>): List<RoleStat> {
    val byRole = LinkedHashMap<String, LinkedHashMap<String, RecordSummary>>()
    appearances.forEach { a ->
        if (a.isMainArtist) byRole.getOrPut("") { LinkedHashMap() }[a.record.key] = a.record
        a.roles.flatMap { CreditedPeople.roleParts(it) }.map { CreditedPeople.baseRole(it) }.filter { it.isNotEmpty() }.distinct().forEach { role ->
            byRole.getOrPut(role) { LinkedHashMap() }[a.record.key] = a.record
        }
    }
    return byRole.map { (role, records) -> RoleStat(role, records.values.toList()) }
        .sortedWith(compareByDescending<RoleStat> { it.records.size }.thenBy { it.role.lowercase() })
}

/** A person who shares [releaseIds] with an artist. */
data class Collaborator(val id: Long, val name: String, val releaseIds: Set<Long>)

/**
 * The people credited alongside [artistId]: on the releases where the artist appears (any role), the other main artists and whoever
 * played or produced (no technical or creative credits), the most shared releases first.
 */
fun collaboratorsOf(artistId: Long, links: List<SeparationLink>): List<Collaborator> {
    val mine = links.filter { it.personId == artistId }.mapTo(HashSet()) { it.releaseId }
    if (mine.isEmpty()) return emptyList()
    return CreditedPeople.of(links.filter { it.releaseId in mine }, CreditedFilter(CreditedKind.Players, includeMain = true))
        .filter { it.id != artistId }
        .map { Collaborator(it.id, it.name, it.releaseIds) }
        .sortedWith(compareByDescending<Collaborator> { it.releaseIds.size }.thenBy { it.name })
}
