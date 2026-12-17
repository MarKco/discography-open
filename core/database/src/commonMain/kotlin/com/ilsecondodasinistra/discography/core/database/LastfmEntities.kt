package com.ilsecondodasinistra.discography.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An album as Last.fm names it (artist + album; an empty [album] is "the plays of this artist that came with no album"). Plays point here, so a name is stored once.
 * [artistKey]/[albumKey] are the normalized names that tell two spellings of the same album apart from two albums.
 * [trackCount]/[seconds] come from `album.getInfo` when it was asked ([infoCheckedAt] = when, even if Last.fm did not know the album).
 */
@Entity(tableName = "lastfm_albums", indices = [Index(value = ["artistKey", "albumKey"], unique = true)])
data class LastfmAlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val artist: String,
    val album: String,
    val artistKey: String,
    val albumKey: String,
    /** Picture of the album (a Last.fm address), loaded when it is shown. */
    val cover: String? = null,
    val trackCount: Int? = null,
    val seconds: Int? = null,
    val infoCheckedAt: Long? = null,
)

/** One play: when (epoch seconds), of which album, which track. The same moment, album and track is the same play. */
@Entity(tableName = "lastfm_scrobbles", primaryKeys = ["at", "albumId", "track"], indices = [Index("albumId")])
data class LastfmScrobbleEntity(
    val at: Long,
    val albumId: Long,
    val track: String,
)

/** Small facts about the download (user, newest and oldest play, whether the whole history is in, last update, last problem). */
@Entity(tableName = "lastfm_state")
data class LastfmStateEntity(
    @PrimaryKey val name: String,
    val value: String,
)

/**
 * One line of the update log: what a run of the Last.fm update did, kept for a few days so a problem can be spotted ([LastfmDao.pruneLog]).
 * [kind] = FIRST (the long first download), MANUAL (the Settings button), AUTO (the quiet update); [result] = DONE, SKIPPED or FAILED;
 * [detail] = the reason (a skip's, a problem's name) and, for a failure, the exception's own text. [attempt] counts the job's retries (0 = the first try).
 */
@Entity(tableName = "lastfm_log", indices = [Index("at")])
data class LastfmLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Start of the run, epoch millis. */
    val at: Long,
    val kind: String,
    val result: String,
    val durationMs: Long = 0,
    val added: Int = 0,
    val learned: Int = 0,
    val attempt: Int = 0,
    val detail: String? = null,
)

/**
 * The mood of a release of the collection, worked out from its Last.fm tags. [tagsJson] keeps the tags as Last.fm gave them (name and count),
 * so a better classifier can run again without asking; [moods] = the result (`Mood` names, comma separated, empty = tags say nothing).
 * A row exists once Last.fm was asked, whatever the answer. By release, not by copy; not in backups or sync (asked again by each device).
 */
@Entity(tableName = "album_moods")
data class AlbumMoodEntity(
    @PrimaryKey val releaseId: Long,
    val tagsJson: String,
    val moods: String,
    val checkedAt: Long,
)
