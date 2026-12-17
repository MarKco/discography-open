package com.ilsecondodasinistra.discography.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One listening session that reached at least the half-listen threshold.
 * Linked to the catalog by [releaseId] only (no foreign key: the catalog is reseeded).
 */
@Entity(
    tableName = "listens",
    indices = [Index(value = ["releaseId", "startedAt"], unique = true)],
)
data class ListenEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val releaseId: Long,
    /** Collection instance that was put on (informative: listens are counted per release). */
    val instanceKey: String,
    val startedAt: Long,
    val endedAt: Long,
    val listenedMs: Long,
    val durationMs: Long,
    /** 1 = full listen, 0.5 = half listen. */
    val weight: Float,
    /** [SOURCE_NOW_PLAYING], [SOURCE_MANUAL] or [SOURCE_RECOGNIZED]. Older apps read an unknown value as a normal "Metti su". */
    val source: String,
) {
    companion object {
        const val SOURCE_NOW_PLAYING = "now_playing"
        const val SOURCE_MANUAL = "manual"

        /** Put on by "Riconosci il disco" (the microphone heard it). */
        const val SOURCE_RECOGNIZED = "recognized"
    }
}
