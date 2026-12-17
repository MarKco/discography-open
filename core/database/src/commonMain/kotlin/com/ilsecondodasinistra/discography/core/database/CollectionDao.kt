package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    @Query(
        """
        SELECT key, releaseId, title, artist, year, originalYear, label, catalogNumber, formatDisplay,
            formatCategory, discCount, rating, folder, genres, styles, dateAdded, released, originalReleased, coverPath,
            coverThumbPath, coverWidth, coverHeight, searchText, trackTitles, creditNames, mediaCondition, live
        FROM records
        """,
    )
    fun observeSummaries(): Flow<List<RecordSummaryRow>>

    /** Names of the artists Discogs knows (synthetic ids of people only MusicBrainz knows are left out), to give a credit its Discogs id. */
    @Query("SELECT id, name FROM artists WHERE id > 0 AND id < 1000000000000")
    suspend fun artistNames(): List<ArtistNameRow>

    @Query("UPDATE records SET live = :live WHERE key = :key")
    suspend fun updateLive(key: String, live: String)

    @Query("UPDATE records SET originalReleased = :date WHERE key = :key")
    suspend fun updateOriginalReleased(key: String, date: String?)

    /** Every record with its full detail (heavy: only for whole-collection statistics). */
    @Query("SELECT * FROM records")
    fun observeAllRecords(): Flow<List<RecordEntity>>

    /** The full detail of one copy per release (a release owned twice counts once): for what needs every tracklist, not the whole entity. */
    @Query("SELECT releaseId AS releaseId, detailJson AS detailJson FROM records GROUP BY releaseId")
    suspend fun releaseDetails(): List<ReleaseDetailRow>

    @Query("SELECT * FROM records WHERE key = :key")
    fun observeRecord(key: String): Flow<RecordEntity?>

    @Query("SELECT key FROM records")
    suspend fun recordKeys(): List<String>

    @Query("SELECT key FROM records")
    fun observeKeys(): Flow<List<String>>

    @Query("SELECT DISTINCT releaseId FROM records")
    suspend fun releaseIds(): List<Long>

    /** Key, release and "date added" of every copy: what identifies it across a rebuilt catalog. */
    @Query("SELECT key, releaseId, dateAdded FROM records")
    suspend fun copyIdentities(): List<CopyIdentity>

    /** Artists MusicBrainz told something about (nationality, type, years). */
    @Query("SELECT id, country, type, beginYear, endYear, ended, gender, memberGenders FROM artists WHERE country IS NOT NULL OR type IS NOT NULL OR gender IS NOT NULL")
    fun observeArtistFacts(): Flow<List<ArtistFactRow>>

    /** Artists with their members listed (bands), for the quiz's "who is not in this band". */
    @Query("SELECT id, name, members FROM artists WHERE members != '[]'")
    suspend fun artistMembers(): List<ArtistMembersRow>

    /** The main artists of every copy with their gender data, for the gender verdict of each record. */
    @Query(
        """
        SELECT records.releaseId AS releaseId, records.key AS recordKey, artists.type AS type, artists.gender AS gender, artists.memberGenders AS memberGenders
        FROM records JOIN record_artists ON record_artists.recordKey = records.key AND record_artists.isMain = 1
        LEFT JOIN artists ON artists.id = record_artists.artistId
        """,
    )
    fun observeMainArtistGenders(): Flow<List<RecordArtistGenderRow>>

    /** The main artists of every copy with their MusicBrainz country, for the nationality of each record (filters, Ascolti). */
    @Query(
        """
        SELECT records.releaseId AS releaseId, records.key AS recordKey, artists.country AS country
        FROM records JOIN record_artists ON record_artists.recordKey = records.key AND record_artists.isMain = 1
        LEFT JOIN artists ON artists.id = record_artists.artistId
        """,
    )
    fun observeMainArtistCountries(): Flow<List<RecordArtistCountryRow>>

    /**
     * Main artists of the records whose MusicBrainz data was never asked (the catalog shipped in the APK has it all).
     * Not people nor bands, never asked: Various (194), Unknown Artist (355), as `DiscogsMapper.IGNORED_ARTISTS`.
     */
    @Query(
        """
        SELECT DISTINCT artists.id, artists.name FROM artists JOIN record_artists ON record_artists.artistId = artists.id
        WHERE record_artists.isMain = 1 AND (artists.brainzChecked = 0 OR artists.genderChecked = 0) AND artists.id > 0
          AND artists.id NOT IN (194, 355) AND artists.name NOT LIKE 'Various%'
        """,
    )
    suspend fun artistsToLookUp(): List<ArtistNameRow>

    @Query(
        """
        SELECT COUNT(DISTINCT artists.id) FROM artists JOIN record_artists ON record_artists.artistId = artists.id
        WHERE record_artists.isMain = 1 AND (artists.brainzChecked = 0 OR artists.genderChecked = 0) AND artists.id > 0
          AND artists.id NOT IN (194, 355) AND artists.name NOT LIKE 'Various%'
        """,
    )
    fun observeArtistsToLookUp(): Flow<Int>

    @Query(
        """
        UPDATE artists SET country = :country, type = :type, beginYear = :beginYear, endYear = :endYear, ended = :ended,
        gender = :gender, memberGenders = :memberGenders, brainzChecked = 1, genderChecked = 1 WHERE id = :id
        """,
    )
    suspend fun updateArtistOrigin(
        id: Long, country: String?, type: String?, beginYear: Int?, endYear: Int?, ended: Boolean, gender: String?, memberGenders: String,
    )

    @Query("SELECT * FROM artists WHERE id = :id")
    fun observeArtist(id: Long): Flow<ArtistEntity?>

    @Query("SELECT * FROM record_artists WHERE artistId = :artistId")
    fun observeArtistLinks(artistId: Long): Flow<List<RecordArtistEntity>>

    /** Artists with a photo and at least [minRecords] records as main artist. */
    @Query(
        """
        SELECT artists.*, COUNT(DISTINCT record_artists.recordKey) AS recordCount
        FROM artists JOIN record_artists ON record_artists.artistId = artists.id AND record_artists.isMain = 1
        WHERE artists.imagePath IS NOT NULL
        GROUP BY artists.id
        HAVING recordCount >= :minRecords
        ORDER BY artists.id
        """,
    )
    suspend fun artistsWithPhoto(minRecords: Int): List<ArtistCountRow>

    @Query("SELECT * FROM artists WHERE id = :id")
    suspend fun artist(id: Long): ArtistEntity?

    /** Every record ↔ artist link with the artist's name and members (for "most present" stats). */
    @Query(
        """
        SELECT record_artists.recordKey, record_artists.isMain, record_artists.role, artists.id AS artistId, artists.name, artists.members
        FROM record_artists JOIN artists ON artists.id = record_artists.artistId
        """,
    )
    suspend fun artistLinks(): List<ArtistLinkRow>

    /** Every person credited on a release of the collection (main artists and credit roles, track credits included). */
    @Query(
        """
        SELECT records.releaseId AS releaseId, record_artists.isMain AS isMain, record_artists.role AS role, artists.id AS artistId, artists.name AS name
        FROM record_artists JOIN records ON records.key = record_artists.recordKey JOIN artists ON artists.id = record_artists.artistId
        """,
    )
    suspend fun separationLinks(): List<SeparationLinkRow>

    /** Emits at every write to the credits (records added, removed or enriched): the trigger to read [separationLinks] again. */
    @Query("SELECT COUNT(*) FROM record_artists")
    fun observeCreditRows(): Flow<Int>

    @Query("SELECT COUNT(*) FROM records")
    suspend fun recordCount(): Int

    @Query("SELECT COUNT(*) FROM records")
    fun observeRecordCount(): Flow<Int>

    @Query("SELECT DISTINCT releaseId FROM records")
    fun observeReleaseIds(): Flow<List<Long>>

    @Insert
    suspend fun insertRecords(records: List<RecordEntity>)

    @Insert
    suspend fun insertArtists(artists: List<ArtistEntity>)

    @Insert
    suspend fun insertRecordArtists(links: List<RecordArtistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(records: List<RecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArtists(artists: List<ArtistEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArtistsIfAbsent(artists: List<ArtistEntity>)

    @Query("DELETE FROM records WHERE key = :key")
    suspend fun deleteRecord(key: String)

    @Query("DELETE FROM record_artists WHERE recordKey = :key")
    suspend fun deleteRecordArtists(key: String)

    /** Artists no record points to anymore (after a removal). */
    @Query("DELETE FROM artists WHERE id NOT IN (SELECT artistId FROM record_artists)")
    suspend fun deleteOrphanArtists()

    @Query("SELECT * FROM records WHERE key = :key")
    suspend fun record(key: String): RecordEntity?

    @Query("DELETE FROM records")
    suspend fun clearRecords()

    @Query("DELETE FROM artists")
    suspend fun clearArtists()

    @Query("DELETE FROM record_artists")
    suspend fun clearRecordArtists()

    @Transaction
    suspend fun replaceAll(records: List<RecordEntity>, artists: List<ArtistEntity>, links: List<RecordArtistEntity>) {
        clearRecordArtists()
        clearArtists()
        clearRecords()
        insertRecords(records)
        insertArtists(artists)
        insertRecordArtists(links)
    }
}

/** A release with its `RecordDto` JSON. */
data class ReleaseDetailRow(val releaseId: Long, val detailJson: String)
