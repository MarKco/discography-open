package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.LiveState
import kotlinx.serialization.Serializable

/**
 * Offline snapshot of the collection, produced by `:tools:importer` and shipped
 * inside the APK assets (`catalog/catalog.json`). The app seeds Room from it.
 *
 * Image paths are relative to the `catalog/` assets folder.
 */
@Serializable
data class CatalogBundle(
    val version: Int,
    val generatedAt: String,
    val records: List<RecordDto>,
    val artists: List<ArtistDto>,
    /** First snapshot of the Discogs prices, one per release (see [MarketDto]). */
    val market: List<MarketDto> = emptyList(),
)

@Serializable
data class RecordDto(
    /** Stable key of the collection item: a release may appear more than once. */
    val instanceKey: String,
    val releaseId: Long,
    val masterId: Long? = null,
    val title: String,
    val artistsDisplay: String,
    val artists: List<ArtistCreditDto> = emptyList(),
    val year: Int? = null,
    val originalYear: Int? = null,
    val released: String? = null,
    /** Date of the first release (`YYYY`, `YYYY-MM`, `YYYY-MM-DD`: see [OriginalRelease]); `released` is the date of this pressing. Null = not resolved yet. */
    val originalReleased: String? = null,
    /** Records added from the app only: false = MusicBrainz/Discogs could not be asked yet, a background job does it. */
    val originalReleasedChecked: Boolean = false,
    /** Records added from the app only: false = MusicBrainz was never asked for credits (see [CreditMerge]), a background job does it. */
    val mbCreditsChecked: Boolean = false,
    /** The main release of the master was looked at for credits the owned pressing lacks (false = never asked: new adds, older ones, restored backups). */
    val mainCreditsChecked: Boolean = false,
    /** Whether this is a live recording (see [LiveDetector]); [LiveState.None] also for files written before it existed. */
    val live: LiveState = LiveState.None,
    /** Records added from the app only: false = MusicBrainz was never asked for the type of the release group (the value above is the guess from the words). */
    val liveChecked: Boolean = false,
    val country: String? = null,
    val labels: List<LabelDto> = emptyList(),
    val formatDisplay: String,
    val formats: List<FormatDto> = emptyList(),
    val discCount: Int = 1,
    val genres: List<String> = emptyList(),
    val styles: List<String> = emptyList(),
    val tracklist: List<TrackDto> = emptyList(),
    val credits: List<CreditDto> = emptyList(),
    val companies: List<CompanyDto> = emptyList(),
    val identifiers: List<IdentifierDto> = emptyList(),
    val images: List<ImageDto> = emptyList(),
    val releaseNotes: String? = null,
    val communityRating: Double? = null,
    val communityRatingCount: Int? = null,
    val communityHave: Int? = null,
    val communityWant: Int? = null,
    /** Discogs' `estimated_weight` in grams (sleeve included); null = not known (older records, files written before it existed). */
    val estimatedWeight: Int? = null,
    /** Discogs was asked for the weight of an added record that had none (answered, with a figure or without). */
    val weightChecked: Boolean = false,
    // Personal collection data (from the Discogs CSV export)
    val catalogNumber: String,
    val labelDisplay: String,
    val rating: Int? = null,
    val folder: String,
    val dateAdded: String,
    val mediaCondition: String? = null,
    val sleeveCondition: String? = null,
    val collectionNotes: String? = null,
    /** What the collection notes say about the purchase (a suggestion: see [PurchaseDto]). */
    val purchase: PurchaseDto? = null,
)

@Serializable
data class ArtistCreditDto(
    val artistId: Long,
    val name: String,
    val anv: String? = null,
    val join: String? = null,
)

@Serializable
data class LabelDto(val name: String, val catno: String? = null)

@Serializable
data class FormatDto(
    val name: String,
    val qty: Int = 1,
    val descriptions: List<String> = emptyList(),
    val text: String? = null,
)

@Serializable
data class TrackDto(
    val position: String,
    val type: String = "track",
    val title: String,
    val duration: String? = null,
    val artists: List<ArtistCreditDto> = emptyList(),
    val credits: List<CreditDto> = emptyList(),
)

@Serializable
data class CreditDto(
    val artistId: Long,
    val name: String,
    val anv: String? = null,
    val role: String,
    val tracks: String? = null,
    /** Added from MusicBrainz by the importer (see [CreditMerge]); the Discogs credits never carry it. */
    val mb: Boolean = false,
    /** Taken from the main release of the master (the original edition) because the owned pressing lacks it (see [MainReleaseCredits]). */
    val main: Boolean = false,
)

@Serializable
data class CompanyDto(val name: String, val role: String, val catno: String? = null)

@Serializable
data class IdentifierDto(val type: String, val value: String, val description: String? = null)

@Serializable
data class ImageDto(
    val path: String,
    val thumbPath: String,
    val width: Int,
    val height: Int,
    val primary: Boolean,
)

@Serializable
data class ArtistDto(
    val id: Long,
    val name: String,
    val realName: String? = null,
    val profile: String? = null,
    val imagePath: String? = null,
    val members: List<String> = emptyList(),
    val groups: List<String> = emptyList(),
    val nameVariations: List<String> = emptyList(),
    /** ISO 3166-1 alpha-2 country the artist comes from (MusicBrainz); null when unknown. */
    val country: String? = null,
    /** MusicBrainz artist type: "Person", "Group", "Orchestra"…; null when unknown. */
    val type: String? = null,
    /** Birth year of a person, formation year of a group. */
    val beginYear: Int? = null,
    /** Death or break-up year, when known. */
    val endYear: Int? = null,
    /** The person died or the group split up (whether or not the year is known). */
    val ended: Boolean = false,
    /** MusicBrainz was asked about this artist (whatever it answered): artists without it are looked up again later. */
    val brainzChecked: Boolean = false,
    /** "M", "F" or "O" for a person (a hand-made verdict for a band); null = unknown. */
    val gender: String? = null,
    /** One character per member of a band (M, F, O or `?`), from MusicBrainz. */
    val memberGenders: String = "",
    /** The gender data (and the members of a band) were asked of MusicBrainz. */
    val genderChecked: Boolean = false,
)
