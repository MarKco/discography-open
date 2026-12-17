package com.ilsecondodasinistra.discography.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** A play with the names it needs to be matched with the collection. */
data class LastfmPlayRow(val at: Long, val albumId: Long, val artist: String, val album: String, val track: String)

@Dao
interface LastfmDao {
    @Query("SELECT id FROM lastfm_albums WHERE artistKey = :artistKey AND albumKey = :albumKey")
    suspend fun albumId(artistKey: String, albumKey: String): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlbum(album: LastfmAlbumEntity): Long

    /** The picture is kept once Last.fm gave one (an album's later plays may come without). */
    @Query("UPDATE lastfm_albums SET cover = :cover WHERE id = :id AND cover IS NULL")
    suspend fun setCover(id: Long, cover: String)

    /** Returns the row ids, -1 for a play already stored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertScrobbles(plays: List<LastfmScrobbleEntity>): List<Long>

    @Query("SELECT s.at AS at, s.albumId AS albumId, a.artist AS artist, a.album AS album, s.track AS track FROM lastfm_scrobbles s JOIN lastfm_albums a ON a.id = s.albumId ORDER BY s.at")
    suspend fun plays(): List<LastfmPlayRow>

    @Query("SELECT * FROM lastfm_albums")
    suspend fun albums(): List<LastfmAlbumEntity>

    @Query("SELECT * FROM lastfm_albums WHERE id = :id")
    suspend fun album(id: Long): LastfmAlbumEntity?

    @Query("UPDATE lastfm_albums SET trackCount = :trackCount, seconds = :seconds, cover = COALESCE(cover, :cover), infoCheckedAt = :checkedAt WHERE id = :id")
    suspend fun setInfo(id: Long, trackCount: Int?, seconds: Int?, cover: String?, checkedAt: Long)

    @Query("SELECT COUNT(*) FROM lastfm_scrobbles")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM lastfm_scrobbles")
    suspend fun count(): Int

    @Query("SELECT MAX(at) FROM lastfm_scrobbles")
    suspend fun newestAt(): Long?

    @Query("SELECT MIN(at) FROM lastfm_scrobbles")
    suspend fun oldestAt(): Long?

    @Query("SELECT value FROM lastfm_state WHERE name = :name")
    suspend fun state(name: String): String?

    @Query("SELECT value FROM lastfm_state WHERE name = :name")
    fun observeState(name: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setState(state: LastfmStateEntity)

    @Query("DELETE FROM lastfm_state WHERE name = :name")
    suspend fun clearState(name: String)

    @Query("DELETE FROM lastfm_scrobbles")
    suspend fun deleteScrobbles()

    @Query("DELETE FROM lastfm_albums WHERE infoCheckedAt IS NULL")
    suspend fun deleteAlbumsWithoutInfo()

    @Query("DELETE FROM lastfm_state")
    suspend fun deleteState()

    /** Forget the whole download (another user, "Cancella dati Last.fm"). What was learnt about albums (lengths) stays: it is true whoever played them. */
    @Transaction
    suspend fun clearHistory() {
        deleteScrobbles()
        deleteAlbumsWithoutInfo()
        deleteState()
    }

    @Insert
    suspend fun insertLog(entry: LastfmLogEntity)

    /** Newest first. */
    @Query("SELECT * FROM lastfm_log ORDER BY at DESC, id DESC")
    fun observeLog(): Flow<List<LastfmLogEntity>>

    @Query("DELETE FROM lastfm_log WHERE at < :before")
    suspend fun pruneLog(before: Long)

    @Query("DELETE FROM lastfm_log")
    suspend fun clearLog()
}

@Dao
interface MoodDao {
    @Query("SELECT * FROM album_moods")
    fun observeAll(): Flow<List<AlbumMoodEntity>>

    @Query("SELECT * FROM album_moods")
    suspend fun all(): List<AlbumMoodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: AlbumMoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<AlbumMoodEntity>)

    @Query("DELETE FROM album_moods")
    suspend fun clear()
}
