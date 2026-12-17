package com.ilsecondodasinistra.discography.core.catalog

/**
 * Takes releases out of an existing catalog (every copy of them): the records, their price snapshots, and the artists nobody else in the catalog refers to
 * any more (the catalog never holds an artist without a record: main artists, credits and track credits count). Pure: the importer step `remove-releases`
 * deletes the images of what this returns. The apps that already hold the old catalog reseed on the new `generatedAt` and lose the records; the user's own data
 * (listens, wish-listening, purchases, quiz history) is kept as it is for removed records, like for one deleted in the app.
 */
object CatalogRemoval {
    class Result(val bundle: CatalogBundle, val removedRecords: List<RecordDto>, val removedArtists: List<ArtistDto>)

    private fun artistIds(r: RecordDto): Set<Long> =
        r.artists.map { it.artistId }.toSet() + r.credits.map { it.artistId } + r.tracklist.flatMap { t -> t.credits.map { it.artistId } }

    fun remove(bundle: CatalogBundle, releaseIds: Set<Long>): Result {
        val (gone, kept) = bundle.records.partition { it.releaseId in releaseIds }
        if (gone.isEmpty()) return Result(bundle, emptyList(), emptyList())
        val stillUsed = kept.flatMapTo(HashSet()) { artistIds(it) }
        val candidates = gone.flatMapTo(HashSet()) { artistIds(it) }
        val (orphans, artists) = bundle.artists.partition { it.id in candidates && it.id !in stillUsed }
        val market = bundle.market.filter { it.releaseId !in releaseIds }
        return Result(bundle.copy(records = kept, artists = artists, market = market), gone, orphans)
    }
}
