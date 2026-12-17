package com.ilsecondodasinistra.discography.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/**
 * Lyrics and notes (Genius annotations) downloaded in the background for a release added from the app: the catalog's own live in the assets, these have no file there.
 * [lyricsJson] / [notesJson] = position → `TrackLyrics` / list of `TrackNote`, as the asset files; the two `…Checked` flags say whether that source answered (false = ask again later).
 * Per release (copies share it). Not in backups nor in the sync: a restored record simply gets them again.
 */
@Entity("added_song_texts")
data class AddedSongTextEntity(
    @PrimaryKey val releaseId: Long,
    val lyricsJson: String,
    val notesJson: String,
    val lyricsChecked: Boolean,
    val notesChecked: Boolean,
    /** `translations/<releaseId>.json` format (position → translation), found on the translation sites and in the bundled books. */
    @ColumnInfo(defaultValue = "{}") val translationsJson: String = "{}",
    @ColumnInfo(defaultValue = "0") val translationsChecked: Boolean = false,
)

@Dao
interface AddedSongTextDao {
    @Query("SELECT * FROM added_song_texts WHERE releaseId = :releaseId")
    suspend fun get(releaseId: Long): AddedSongTextEntity?

    @Query("SELECT * FROM added_song_texts")
    suspend fun all(): List<AddedSongTextEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AddedSongTextEntity)

    @Query("DELETE FROM added_song_texts WHERE releaseId = :releaseId")
    suspend fun delete(releaseId: Long)
}
