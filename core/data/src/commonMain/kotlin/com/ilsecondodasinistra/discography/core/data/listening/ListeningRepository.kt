package com.ilsecondodasinistra.discography.core.data.listening

import com.ilsecondodasinistra.discography.core.database.ListenDao
import com.ilsecondodasinistra.discography.core.database.ListenEntity
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.Record
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ListeningRepository {
    /** Every listen, newest first. */
    fun observeListens(): Flow<List<Listen>>
    fun observeReleaseListens(releaseId: Long): Flow<List<Listen>>
    /** Sum of the weights of every listen (the "N ascolti" of the settings), without loading them. */
    fun observeTotalWeight(): Flow<Float>
    /** Adds a listen that happened without the app ("Segna come ascoltato…"). */
    suspend fun addManual(record: Record, startedAt: Long, weight: Float)
    /** Changes date/time and weight of a listen (from the record's history). */
    suspend fun update(listen: Listen)
    suspend fun delete(id: Long)
    /** Puts back a deleted listen ("Annulla"). */
    suspend fun restore(listen: Listen)
}

internal class RoomListeningRepository constructor(
    private val dao: ListenDao,
) : ListeningRepository {

    override fun observeListens(): Flow<List<Listen>> = dao.observeAll().map { rows -> rows.map { it.toListen() } }

    override fun observeTotalWeight(): Flow<Float> = dao.observeTotalWeight()

    override fun observeReleaseListens(releaseId: Long): Flow<List<Listen>> =
        dao.observeRelease(releaseId).map { rows -> rows.map { it.toListen() } }

    override suspend fun addManual(record: Record, startedAt: Long, weight: Float) {
        val duration = RecordDuration.of(record).totalMs
        // Just under half for a half listen: half the record is already a full one (see ListenWeight, and update below).
        val listened = if (weight >= ListenWeight.FULL) duration else (duration / 2 - 1).coerceAtLeast(0)
        dao.insert(
            ListenEntity(
                releaseId = record.summary.releaseId,
                instanceKey = record.summary.key,
                startedAt = startedAt,
                endedAt = startedAt + listened,
                listenedMs = listened,
                durationMs = duration,
                weight = weight,
                source = ListenEntity.SOURCE_MANUAL,
            ),
        )
    }

    override suspend fun update(listen: Listen) {
        // Weight changes keep the listened time consistent with the thresholds.
        val listened = if (listen.weight >= ListenWeight.FULL) {
            maxOf(listen.listenedMs, listen.durationMs / 2)
        } else {
            minOf(listen.listenedMs, listen.durationMs / 2 - 1).coerceAtLeast(0)
        }
        dao.update(listen.copy(listenedMs = listened, endedAt = listen.startedAt + listened).toEntity())
    }

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun restore(listen: Listen) {
        dao.insert(listen.toEntity())
    }
}

internal fun Listen.toEntity() = ListenEntity(
    id = id,
    releaseId = releaseId,
    instanceKey = instanceKey,
    startedAt = startedAt,
    endedAt = endedAt,
    listenedMs = listenedMs,
    durationMs = durationMs,
    weight = weight,
    source = when {
        manual -> ListenEntity.SOURCE_MANUAL
        recognized -> ListenEntity.SOURCE_RECOGNIZED
        else -> ListenEntity.SOURCE_NOW_PLAYING
    },
)

internal fun ListenEntity.toListen() = Listen(
    id = id,
    releaseId = releaseId,
    instanceKey = instanceKey,
    startedAt = startedAt,
    endedAt = endedAt,
    listenedMs = listenedMs,
    durationMs = durationMs,
    weight = weight,
    manual = source == ListenEntity.SOURCE_MANUAL,
    recognized = source == ListenEntity.SOURCE_RECOGNIZED,
)
