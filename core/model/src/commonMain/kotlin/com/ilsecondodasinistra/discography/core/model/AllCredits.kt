package com.ilsecondodasinistra.discography.core.model

/**
 * Credits of the whole record: the release-level ones plus the people Discogs lists only on single tracks
 * (often the musicians: the release carries just the producer and the technicians).
 */
fun Record.allCredits(): List<Credit> = mergeCredits(credits, tracklist)

/**
 * A person with a role already in [releaseCredits] adds nothing; every other (person, role) found on tracks becomes
 * a credit whose [Credit.tracks] lists where it appears ("A1–A3, B2"), null when it covers every track.
 */
fun mergeCredits(releaseCredits: List<Credit>, tracklist: List<Track>): List<Credit> {
    val tracks = tracklist.filter { it.type == TrackType.Track && it.position.isNotBlank() }
    val covered = releaseCredits.mapTo(HashSet()) { it.person() to it.role.lowercase() }
    val byPersonAndRole = LinkedHashMap<Pair<String, String>, MutableList<Credit>>()
    val positions = LinkedHashMap<Pair<String, String>, MutableSet<String>>()
    tracks.forEach { track ->
        track.credits.forEach { credit ->
            val key = credit.person() to credit.role.lowercase()
            if (key in covered) return@forEach
            byPersonAndRole.getOrPut(key) { mutableListOf() } += credit
            positions.getOrPut(key) { linkedSetOf() } += track.position
        }
    }
    val added = byPersonAndRole.map { (key, list) ->
        val first = list.first()
        first.copy(tracks = describePositions(tracks.map { it.position }, positions.getValue(key)))
    }
    return releaseCredits + added
}

/** Credits without a Discogs id all share id 0: those are told apart by name. */
private fun Credit.person(): String = if (artistId > 0) "#$artistId" else name

/** [wanted] in the order of [all], runs of three or more shortened ("A1–A4"); null when it is every track. */
private fun describePositions(all: List<String>, wanted: Set<String>): String? {
    val indexes = all.indices.filter { all[it] in wanted }
    if (indexes.isEmpty() || indexes.size == all.size) return null
    val runs = mutableListOf<List<Int>>()
    indexes.forEach { i ->
        val last = runs.lastOrNull()
        if (last != null && last.last() == i - 1) runs[runs.lastIndex] = last + i else runs += listOf(i)
    }
    return runs.joinToString(", ") { run ->
        if (run.size >= 3) "${all[run.first()]}–${all[run.last()]}" else run.joinToString(", ") { all[it] }
    }
}
