package com.ilsecondodasinistra.discography.core.model

/** The two "Accreditati" classifications: who played or produced, and everyone else (design, photos, mastering, mix, writing…). */
enum class CreditedKind { Players, Others }

/**
 * What an "Accreditati" card counts. A person counts on a release for the [kind] of role they have there, so someone who produced
 * and mixed is in both rankings. With [includeMain] off (always, for [CreditedKind.Others]) a person doesn't count on the
 * releases where they are a main artist; on, main artists count there as well (as "Artista principale") in [CreditedKind.Players].
 * [excludeAuthors] (only [CreditedKind.Others]) leaves out the roles of whoever wrote the words, music or song.
 */
data class CreditedFilter(val kind: CreditedKind, val includeMain: Boolean = false, val excludeAuthors: Boolean = false) {
    companion object {
        /** Every combination the cards can show: the cards compute them all and the switches only pick one. */
        val ALL = listOf(
            CreditedFilter(CreditedKind.Players),
            CreditedFilter(CreditedKind.Players, includeMain = true),
            CreditedFilter(CreditedKind.Others),
            CreditedFilter(CreditedKind.Others, excludeAuthors = true),
        )
    }
}

/** A credited person, with the releases where the filter lets them count and what they did ([roles], empty string = main artist). */
data class CreditedPerson(val id: Long, val name: String, val releaseIds: Set<Long>, val roles: List<String>)

object CreditedPeople {
    private val DISCOGS_SUFFIX = Regex("""\s*\(\d+\)$""")

    private val AUTHOR_ROLES = listOf("written", "lyrics", "words by", "text by", "composed", "music by", "songwriter", "libretto")

    /** Whoever wrote the words, the music or the song itself (not arrangers, orchestrators or translators). */
    fun isAuthorRole(role: String): Boolean = AUTHOR_ROLES.any { role.contains(it, ignoreCase = true) }

    private fun isPlayerRole(role: String) = CreditRoles.isProducer(role) || CreditRoles.isMusician(role)

    private val BRACKETS = Regex("""\s*\[[^\]]*]""")

    /** A role without the detail Discogs puts in square brackets: "Drums [Acoustic And Electric Drums]" is "Drums". */
    fun baseRole(role: String): String = role.replace(BRACKETS, "").trim()

    /** Discogs joins several roles in one ("Vocals, Guitar, Lyrics By [Words]"): they are told apart at the commas outside the brackets. */
    fun roleParts(role: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0
        role.forEach { c ->
            when {
                c == '[' -> depth++
                c == ']' -> depth = (depth - 1).coerceAtLeast(0)
            }
            if (c == ',' && depth == 0) {
                parts += current.toString().trim()
                current.clear()
            } else {
                current.append(c)
            }
        }
        parts += current.toString().trim()
        return parts.filter { it.isNotEmpty() }
    }

    /** Everyone credited on the releases of [links] (main artists, credits and track credits), the filter applied. Unordered. */
    fun of(links: List<SeparationLink>, filter: CreditedFilter): List<CreditedPerson> = of(links, listOf(filter)).getValue(filter)

    /**
     * [of] for several filters in one pass over [links]. Each distinct role and name is looked at once: the collection has tens of
     * thousands of credits but a few thousand roles, and telling a role's kind takes dozens of string searches.
     */
    fun of(links: List<SeparationLink>, filters: List<CreditedFilter>): Map<CreditedFilter, List<CreditedPerson>> {
        // Where a person is the main artist: unless included they don't count there, whatever else they are credited as.
        val mainOn = HashMap<Long, HashSet<Long>>()
        links.forEach { if (it.isMain) mainOn.getOrPut(it.personId) { HashSet() } += it.releaseId }
        val partsOf = HashMap<String, List<RolePart>>()
        val cleanNames = HashMap<String, String>()
        val tallies = filters.associateWith { Tally() }
        links.forEach { link ->
            if (link.personId <= 0 || link.personId in SeparationGraph.IGNORED || link.name.startsWith("Various")) return@forEach
            val mainHere = mainOn[link.personId]?.contains(link.releaseId) == true
            val name = cleanNames.getOrPut(link.name) { link.name.replace(DISCOGS_SUFFIX, "").trim() }
            val parts = if (link.isMain) emptyList() else partsOf.getOrPut(link.role) {
                roleParts(link.role).map { RolePart(it, isPlayerRole(it), isAuthorRole(it)) }
            }
            tallies.forEach { (filter, tally) ->
                val players = filter.kind == CreditedKind.Players
                if (mainHere && !(filter.includeMain && players)) return@forEach
                if (link.isMain) {
                    if (players) tally.add(link, name, "")
                } else {
                    // Each role of the credit goes to the ranking it belongs to.
                    parts.forEach { part ->
                        if (part.player == players && !(filter.excludeAuthors && !players && part.author)) tally.add(link, name, part.role)
                    }
                }
            }
        }
        return tallies.mapValues { (_, tally) -> tally.people() }
    }

    private class RolePart(val role: String, val player: Boolean, val author: Boolean)

    /** What one filter has gathered so far. */
    private class Tally {
        private val releases = HashMap<Long, MutableSet<Long>>()
        private val roles = HashMap<Long, HashMap<String, MutableSet<Long>>>()
        private val names = HashMap<Long, HashMap<String, Int>>()

        fun add(link: SeparationLink, name: String, role: String) {
            releases.getOrPut(link.personId) { linkedSetOf() } += link.releaseId
            roles.getOrPut(link.personId) { HashMap() }.getOrPut(role) { linkedSetOf() } += link.releaseId
            names.getOrPut(link.personId) { HashMap() }.merge(name, 1, Int::plus)
        }

        fun people(): List<CreditedPerson> = releases.map { (id, releaseIds) ->
            CreditedPerson(
                id = id,
                name = names.getValue(id).entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).first().key,
                releaseIds = releaseIds,
                roles = roles.getValue(id).entries.sortedWith(compareByDescending<Map.Entry<String, Set<Long>>> { it.value.size }.thenBy { it.key }).map { it.key },
            )
        }
    }
}

/** A credited person with the listens of the records they are credited on (each record once, whatever the roles). */
data class CreditedStat(val person: CreditedPerson, val listens: Float, val hours: Float, val records: List<RecordStat>)

/**
 * [people] ranked by what [records] (one per release, with its listens in the period) gives them, the [limit] first;
 * people with no listens are left out.
 */
fun creditedStats(people: List<CreditedPerson>, records: List<RecordStat>, measure: StatsMeasure, limit: Int): List<CreditedStat> {
    val byRelease = records.associateBy { it.record.releaseId }
    fun RecordStat.value() = if (measure == StatsMeasure.Listens) listens else hours
    return people.mapNotNull { person ->
        val own = person.releaseIds.mapNotNull { byRelease[it] }
        if (own.isEmpty()) null else person to own
    }
        .map { (person, own) -> Triple(person, own, own.sumOf { it.value().toDouble() }.toFloat()) }
        .filter { it.third > 0f }
        .sortedWith(compareByDescending<Triple<CreditedPerson, List<RecordStat>, Float>> { it.third }.thenBy { it.first.name })
        .take(limit)
        .map { (person, own, _) ->
            CreditedStat(person, own.sumOf { it.listens.toDouble() }.toFloat(), own.sumOf { it.hours.toDouble() }.toFloat(), own.sortedByDescending { it.value() })
        }
}
