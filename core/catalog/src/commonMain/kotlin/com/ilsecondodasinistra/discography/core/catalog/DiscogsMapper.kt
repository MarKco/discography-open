package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.TurntableMedia
import kotlinx.serialization.json.JsonObject

/** The personal side of a record: what the Discogs CSV export holds for a collection instance. */
data class CollectionInfo(
    val formatDisplay: String = "",
    val catalogNumber: String = "",
    val labelDisplay: String = "",
    val rating: Int? = null,
    val folder: String = "",
    val dateAdded: String = "",
    val mediaCondition: String? = null,
    val sleeveCondition: String? = null,
    val collectionNotes: String? = null,
    /** Used when the release JSON is missing (the CSV is all there is). */
    val fallbackTitle: String = "",
    val fallbackArtist: String = "",
    val fallbackYear: Int? = null,
) {
    companion object {
        const val DEFAULT_FOLDER = "Uncategorized"
        private val ABBREVIATIONS = mapOf(
            "Reissue" to "RE", "Remastered" to "RM", "Repress" to "RP", "Limited Edition" to "Ltd",
            "Numbered" to "Num", "Deluxe Edition" to "Dlx", "Compilation" to "Comp", "Promo" to "Promo",
        )

        /**
         * The info of a release added by hand (no CSV row): derived from the release itself,
         * in the same shape as the export ("2xLP, Album, RE, RM").
         */
        fun forNewRelease(release: JsonObject, dateAdded: String): CollectionInfo {
            val mapper = DiscogsMapper()
            val formats = release.array("formats").mapNotNull { it.obj() }
            val disc = formats.firstOrNull { it.str("name") !in DiscogsMapper.NON_DISC_FORMATS } ?: formats.firstOrNull()
            val qty = disc?.str("qty")?.toIntOrNull() ?: 1
            val descriptions = disc?.strings("descriptions").orEmpty()
            val kind = descriptions.firstOrNull { it == "LP" || it == "EP" || it.endsWith("\"") } ?: disc?.str("name").orEmpty()
            val box = formats.any { it.str("name") == "Box Set" }
            val first = (if (qty > 1) "${qty}x" else "") + kind + if (box) " + Box" else ""
            val rest = (descriptions - kind).map { ABBREVIATIONS[it] ?: it }
            val labels = release.array("labels").mapNotNull { it.obj() }
            return CollectionInfo(
                formatDisplay = (listOf(first) + rest).filter { it.isNotBlank() }.joinToString(", "),
                catalogNumber = labels.firstNotNullOfOrNull { it.str("catno")?.takeIf { c -> c != "none" } }.orEmpty(),
                labelDisplay = labels.mapNotNull { it.str("name")?.let(mapper::cleanName) }.distinct().joinToString(", "),
                folder = DEFAULT_FOLDER,
                dateAdded = dateAdded,
            )
        }
    }
}

/**
 * Discogs JSON → catalog DTOs. Pure (no files, no network) so the same code builds the bundled
 * catalog in `:tools:importer` and the releases added from the app.
 * [artistNames] resolves `[a123]` mentions in profiles and notes.
 */
class DiscogsMapper(
    private val artistNames: Map<Long, String> = emptyMap(),
    /** Shops [PurchaseNoteParser] recognises in the collection notes. */
    private val shops: ShopTable = ShopTable.COMMON,
) {

    /** Id → name of every artist and credited person in [release]. */
    fun artistNames(release: JsonObject): Map<Long, String> {
        val all = release.array("artists") + release.array("extraartists") +
            release.array("tracklist").flatMap { t -> t.obj()?.let { it.array("artists") + it.array("extraartists") }.orEmpty() }
        return all.mapNotNull { it.obj() }.mapNotNull { a ->
            val id = a.long("id") ?: return@mapNotNull null
            a.str("name")?.let { id to cleanName(it) }
        }.toMap()
    }

    fun record(
        info: CollectionInfo,
        releaseId: Long,
        key: String,
        release: JsonObject?,
        master: JsonObject?,
        images: List<ImageDto>,
        /** First release date from MusicBrainz and `released` of the master's main release, when known ([OriginalRelease.resolve]). */
        brainzDate: String? = null,
        mainReleaseDate: String? = null,
        originalReleasedChecked: Boolean = false,
    ): RecordDto {
        val formats = release?.array("formats").orEmpty().mapNotNull { it.obj() }.map {
            FormatDto(
                name = it.str("name") ?: "",
                qty = it.str("qty")?.toIntOrNull() ?: 1,
                descriptions = it.strings("descriptions"),
                text = it.str("text"),
            )
        }
        val year = release?.int("year")?.takeIf { it > 0 } ?: info.fallbackYear?.takeIf { it > 0 }
        val originalYear = master?.int("year")?.takeIf { it > 0 }?.let { if (year != null) minOf(it, year) else it }
        val released = release?.str("released")
        return RecordDto(
            instanceKey = key,
            releaseId = releaseId,
            masterId = release?.long("master_id")?.takeIf { it > 0 },
            title = release?.str("title") ?: info.fallbackTitle,
            artistsDisplay = release?.let(::artistsDisplay)?.takeIf { it.isNotBlank() } ?: cleanName(info.fallbackArtist),
            artists = release?.array("artists").orEmpty().mapNotNull { it.obj()?.let(::artistCredit) },
            year = year,
            originalYear = originalYear,
            released = released,
            originalReleased = OriginalRelease.resolve(originalYear ?: year, released, brainzDate, mainReleaseDate),
            originalReleasedChecked = originalReleasedChecked,
            country = release?.str("country"),
            labels = release?.array("labels").orEmpty().mapNotNull { it.obj() }.map {
                LabelDto(cleanName(it.str("name") ?: ""), it.str("catno")?.takeIf { c -> c != "none" })
            }.distinct(),
            formatDisplay = info.formatDisplay,
            formats = formats,
            discCount = TurntableMedia.discCount(formats.map { it.name to it.qty }),
            genres = release?.strings("genres").orEmpty(),
            styles = release?.strings("styles").orEmpty(),
            tracklist = release?.let(::tracklist).orEmpty(),
            credits = release?.array("extraartists").orEmpty().mapNotNull { it.obj()?.let(::credit) },
            companies = release?.array("companies").orEmpty().mapNotNull { it.obj() }.map {
                CompanyDto(cleanName(it.str("name") ?: ""), it.str("entity_type_name") ?: "", it.str("catno"))
            },
            identifiers = release?.array("identifiers").orEmpty().mapNotNull { it.obj() }.mapNotNull {
                IdentifierDto(it.str("type") ?: return@mapNotNull null, it.str("value") ?: return@mapNotNull null, it.str("description"))
            },
            images = images,
            releaseNotes = release?.str("notes")?.let(::cleanMarkup),
            communityRating = release?.child("community")?.child("rating")?.double("average")?.takeIf { it > 0 },
            communityRatingCount = release?.child("community")?.child("rating")?.int("count"),
            communityHave = release?.child("community")?.int("have"),
            communityWant = release?.child("community")?.int("want"),
            estimatedWeight = release?.int("estimated_weight")?.takeIf { it > 0 },
            catalogNumber = info.catalogNumber,
            labelDisplay = info.labelDisplay,
            rating = info.rating?.takeIf { it > 0 },
            folder = info.folder,
            dateAdded = info.dateAdded,
            mediaCondition = info.mediaCondition,
            sleeveCondition = info.sleeveCondition,
            collectionNotes = info.collectionNotes,
            purchase = PurchaseNoteParser.parse(info.collectionNotes, shops),
        )
    }

    /**
     * Image entries of [release], primary first. Files are `<root>/<releaseId>/<index>.webp` plus
     * `<index>_t.webp`; [include] says which indexes were actually downloaded.
     */
    fun images(releaseId: Long, release: JsonObject, root: String = "images/r", include: (index: Int) -> Boolean = { true }): List<ImageDto> {
        val all = release.array("images").mapIndexedNotNull { index, element ->
            val image = element.obj() ?: return@mapIndexedNotNull null
            if (!include(index)) return@mapIndexedNotNull null
            ImageDto(
                "$root/$releaseId/$index.webp",
                "$root/$releaseId/${index}_t.webp",
                image.int("width") ?: 600,
                image.int("height") ?: 600,
                image.str("type") == "primary",
            )
        }
        return all.sortedByDescending { it.primary }
    }

    fun artist(id: Long, a: JsonObject, imagePath: String?): ArtistDto = ArtistDto(
        id = id,
        name = cleanName(a.str("name") ?: artistNames[id] ?: ""),
        realName = a.str("realname"),
        profile = a.str("profile")?.let(::cleanMarkup)?.takeIf { it.isNotBlank() },
        imagePath = imagePath,
        members = a.array("members").mapNotNull { it.obj()?.str("name")?.let(::cleanName) },
        groups = a.array("groups").mapNotNull { it.obj()?.str("name")?.let(::cleanName) },
        nameVariations = a.strings("namevariations").take(10),
    )

    private fun artistsDisplay(release: JsonObject) = joinArtistCredits(
        release.array("artists").mapNotNull { it.obj() }.map { a -> (a.str("anv") ?: cleanName(a.str("name") ?: "")) to a.str("join") },
    )

    private fun artistCredit(a: JsonObject) = a.long("id")?.let { id ->
        ArtistCreditDto(id, cleanName(a.str("name") ?: ""), a.str("anv"), a.str("join"))
    }

    private fun credit(a: JsonObject) = a.long("id")?.let { id ->
        CreditDto(id, cleanName(a.str("name") ?: ""), a.str("anv"), a.str("role") ?: "", a.str("tracks"))
    }

    /** The release-level credits (`extraartists`) of a Discogs release, for the ones with a Discogs id. */
    fun credits(release: JsonObject): List<CreditDto> = release.array("extraartists").mapNotNull { it.obj()?.let(::credit) }

    fun tracklist(release: JsonObject): List<TrackDto> =
        release.array("tracklist").mapNotNull { it.obj() }.flatMap { t ->
            val track = TrackDto(
                position = t.str("position") ?: "",
                type = when (t.str("type_")) { "heading" -> "heading"; "index" -> "index"; else -> "track" },
                title = t.str("title") ?: "",
                duration = t.str("duration"),
                artists = t.array("artists").mapNotNull { it.obj()?.let(::artistCredit) },
                credits = t.array("extraartists").mapNotNull { it.obj()?.let(::credit) },
            )
            val subTracks = t.array("sub_tracks").mapNotNull { it.obj() }.map { s ->
                TrackDto(
                    position = s.str("position") ?: "",
                    title = s.str("title") ?: "",
                    duration = s.str("duration"),
                    artists = s.array("artists").mapNotNull { it.obj()?.let(::artistCredit) },
                    credits = s.array("extraartists").mapNotNull { it.obj()?.let(::credit) },
                )
            }
            listOf(track) + subTracks
        }

    /**
     * Discogs profile/notes markup: [a=Name], [a123], [l=Label], [m123]/[r=123] (links by id), [url=..]text[/url], [b]..[/b].
     * Tags are case-insensitive and may nest ([url=..][i]Title[/i][/url]). Links to a release or master by id have no text to show
     * and are dropped; an artist id is replaced by the artist's name when it is known.
     */
    fun cleanMarkup(text: String): String = text
        .replace(STYLE_TAG, "")
        .replace(ARTIST_ID) { artistNames[it.groupValues[1].toLong()] ?: "" }
        .replace(OTHER_ID, "")
        .replace(NAMED_LINK) { cleanName(it.groupValues[1]) }
        .replace(OTHER_NAMED_LINK, "$1")
        .replace(URL_LINK, "$1")
        .replace("\r\n", "\n")
        // What a dropped link leaves behind: a double space, a space before the full stop or the closing bracket.
        .replace(EXTRA_SPACES, " ")
        .replace(SPACE_BEFORE_PUNCTUATION, "$1")
        .trim()

    /** Discogs disambiguates homonyms with " (2)": useless for display. */
    fun cleanName(name: String) = name.replace(HOMONYM_SUFFIX, "").trim()

    companion object {
        /** Discogs artists that are not people or bands: Various (194), Unknown Artist (355). */
        val IGNORED_ARTISTS = setOf(194L, 355L)
        val NON_DISC_FORMATS = setOf("Box Set", "All Media", "Vinyl Box")

        // Compiled once: cleanName/cleanMarkup run for every artist, label and credit of every release.
        private val NAMED_LINK = Regex("""\[(?:a|l)=([^\]]+)]""", RegexOption.IGNORE_CASE)
        private val OTHER_NAMED_LINK = Regex("""\[(?:m|r)=([^\]]+)]""", RegexOption.IGNORE_CASE)
        private val ARTIST_ID = Regex("""\[a=?(\d+)]""", RegexOption.IGNORE_CASE)
        private val OTHER_ID = Regex("""\[(?:l|m|r)=?\d+]""", RegexOption.IGNORE_CASE)
        private val URL_LINK = Regex("""\[url(?:=[^\]]*)?]([^\[]*)\[/url]""", RegexOption.IGNORE_CASE)
        private val STYLE_TAG = Regex("""\[/?(?:b|i|u)]""", RegexOption.IGNORE_CASE)
        private val EXTRA_SPACES = Regex("""[ \t]{2,}""")
        private val SPACE_BEFORE_PUNCTUATION = Regex("""[ \t]+([.,;:!?)])""")
        private val HOMONYM_SUFFIX = Regex("""\s\(\d+\)$""")
    }
}
