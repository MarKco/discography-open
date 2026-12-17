package com.ilsecondodasinistra.discography.core.model

/** The blocks of a record's detail page under the title (and the gallery), in their default order. */
enum class DetailBlock { MyCopy, Tracklist, Purchase, Listening, Timing, Radar, Credits, Edition }

/** A saved block order made whole: unknown names dropped, repeats ignored, blocks it doesn't mention appended in the default order. */
fun normalizeDetailOrder(names: List<String>): List<DetailBlock> {
    val known = names.mapNotNull { name -> DetailBlock.entries.firstOrNull { it.name == name } }.distinct()
    return known + DetailBlock.entries.filter { it !in known }
}

/** Preferences and backups store the order as comma separated names. */
fun List<DetailBlock>.encodeDetailOrder(): String = joinToString(",") { it.name }

fun decodeDetailOrder(encoded: String?): List<DetailBlock> = normalizeDetailOrder(encoded.orEmpty().split(',').map { it.trim() })
