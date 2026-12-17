package com.ilsecondodasinistra.discography.core.model

import java.text.Normalizer

/** A person credited on a release: main artist ([isMain], empty [role]) or credit role ("Guitar", "Producer"…). */
data class SeparationLink(val releaseId: Long, val personId: Long, val name: String, val role: String, val isMain: Boolean)

/** A person of the graph with the number of releases of the collection where they appear. */
data class SeparationPerson(val id: Long, val name: String, val releaseCount: Int)

/**
 * One step of the path: [releaseId] is a release where both people appear (the first one found), [otherReleases] how many
 * more they share; [fromRoles] / [toRoles] = what each did on it (empty string = main artist).
 */
data class SeparationHop(
    val releaseId: Long,
    val otherReleases: Int,
    val fromRoles: List<String>,
    val toRoles: List<String>,
)

/** Shortest chain between two people: [people] has one more element than [hops]; [shared] = releases where both appear. */
data class SeparationResult(val people: List<SeparationPerson>, val hops: List<SeparationHop>, val shared: List<Long>) {
    /** 1 = they appear on the same release. */
    val degrees: Int get() = hops.size
}

/**
 * People ↔ releases graph of the collection ("degrees of separation"). Two people are one degree apart when they
 * share a release, and the search walks the bipartite graph, so the (huge) person-to-person edges are never built.
 * [onlyMusicians] drops technical and graphic credits ([CreditRoles]), keeping main artists, musicians and producers.
 */
class SeparationGraph(links: List<SeparationLink>, onlyMusicians: Boolean = false) {
    private val releasesOf = HashMap<Long, MutableSet<Long>>()
    private val peopleOf = HashMap<Long, MutableSet<Long>>()
    private val rolesOf = HashMap<Pair<Long, Long>, MutableSet<String>>()
    private val names = HashMap<Long, String>()

    init {
        links.forEach { link ->
            if (link.personId <= 0 || link.personId in IGNORED || link.name.startsWith("Various")) return@forEach
            // Discogs joins roles in one string ("Vocals, Written-By"): the person is kept when any of them is a player role.
            if (onlyMusicians && !(link.isMain || CreditedPeople.roleParts(link.role).any { CreditRoles.isProducer(it) || CreditRoles.isMusician(it) })) return@forEach
            releasesOf.getOrPut(link.personId) { linkedSetOf() } += link.releaseId
            peopleOf.getOrPut(link.releaseId) { linkedSetOf() } += link.personId
            rolesOf.getOrPut(link.personId to link.releaseId) { linkedSetOf() } += if (link.isMain) "" else link.role
            names.putIfAbsent(link.personId, link.name)
        }
    }

    /** Everyone in the graph, by name. */
    val people: List<SeparationPerson> = releasesOf.map { (id, releases) -> SeparationPerson(id, names.getValue(id), releases.size) }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

    private val searchable: List<Pair<SeparationPerson, String>> by lazy { people.map { it to normalize(it.name) } }

    /** People whose name has every word of [query] as the beginning of one of its words, the most present first. */
    fun suggest(query: String, limit: Int = 8): List<SeparationPerson> {
        val tokens = normalize(query).split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()
        return searchable.filter { (_, text) -> tokens.all { text.contains(" $it") } }
            .map { it.first }
            .sortedByDescending { it.releaseCount }
            .take(limit)
    }

    fun person(id: Long): SeparationPerson? = names[id]?.let { SeparationPerson(id, it, releasesOf.getValue(id).size) }

    /** The shortest chain from [from] to [to], or null when they are not connected through the collection. */
    fun find(from: Long, to: Long): SeparationResult? {
        if (from !in releasesOf || to !in releasesOf) return null
        val sharedReleases = sharedReleases(from, to)
        if (from == to) return person(from)?.let { SeparationResult(listOf(it), emptyList(), sharedReleases) }

        // Breadth first over people; a release is expanded once (all its people are reached the first time).
        val cameFrom = HashMap<Long, Pair<Long, Long>>() // person → (previous person, release)
        val seenReleases = HashSet<Long>()
        val queue = ArrayDeque<Long>().apply { add(from) }
        cameFrom[from] = from to -1L
        search@ while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (release in releasesOf.getValue(current)) {
                if (!seenReleases.add(release)) continue
                for (next in peopleOf.getValue(release)) {
                    if (next in cameFrom) continue
                    cameFrom[next] = current to release
                    if (next == to) break@search
                    queue.add(next)
                }
            }
        }
        if (to !in cameFrom) return null

        val chain = ArrayList<Long>().apply { add(to) }
        val via = ArrayList<Long>()
        var cursor = to
        while (cursor != from) {
            val (previous, release) = cameFrom.getValue(cursor)
            via += release
            chain += previous
            cursor = previous
        }
        chain.reverse()
        via.reverse()
        val hops = via.mapIndexed { i, release ->
            val a = chain[i]
            val b = chain[i + 1]
            SeparationHop(
                releaseId = release,
                otherReleases = sharedReleases(a, b).size - 1,
                fromRoles = rolesOf.getValue(a to release).toList(),
                toRoles = rolesOf.getValue(b to release).toList(),
            )
        }
        return SeparationResult(chain.map { person(it) ?: return null }, hops, sharedReleases)
    }

    private fun sharedReleases(a: Long, b: Long): List<Long> {
        val mine = releasesOf[a] ?: return emptyList()
        val theirs = releasesOf[b] ?: return emptyList()
        return mine.filter { it in theirs }
    }

    private fun normalize(text: String): String =
        " " + Normalizer.normalize(text, Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase().replace(SEPARATORS, " ").trim()

    internal companion object {
        val DIACRITICS = Regex("\\p{Mn}+")
        val SEPARATORS = Regex("[^\\p{L}\\p{N}]+")

        /** Various (194) and Unknown Artist (355) connect everyone to everyone. */
        val IGNORED = setOf(194L, 355L)
    }
}
