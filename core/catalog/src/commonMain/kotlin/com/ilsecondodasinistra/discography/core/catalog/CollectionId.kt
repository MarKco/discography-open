package com.ilsecondodasinistra.discography.core.catalog

import java.security.MessageDigest

/**
 * Who a catalog belongs to, without a name: a short hash of the oldest record added (release + date added). The same across rebuilds and
 * new records, different for another person's collection. The folder sync writes it in its files so that a device never merges the data of
 * another collection, and the desktop names its data folder after it.
 */
object CollectionId {
    /** 8 hex digits; null for a catalog with no record. */
    fun of(records: List<RecordDto>): String? {
        val oldest = records.minWithOrNull(compareBy({ it.dateAdded }, { it.releaseId })) ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest("${oldest.releaseId}|${oldest.dateAdded}".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(8)
    }
}
