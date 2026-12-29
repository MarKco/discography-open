package com.ilsecondodasinistra.discography.core.model

import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * The covers as one picture: [columns] × [rows] square tiles. The colours follow each other from lane to lane (a lane is a row on an upright wall, a column on one
 * lying on its side) and every lane goes from its lightest cover to its darkest.
 */
class CoverWall<T>(private val lanes: List<List<T>>, private val sideways: Boolean, private val laneLength: Int) {
    val columns: Int get() = if (sideways) lanes.size else laneLength
    val rows: Int get() = if (sideways) laneLength else lanes.size

    data class Tile<T>(val item: T, val column: Int, val row: Int)

    val tiles: List<Tile<T>> = lanes.flatMapIndexed { lane, items ->
        items.mapIndexed { i, item -> if (sideways) Tile(item, lane, i) else Tile(item, i, lane) }
    }

    /** What hangs there; null on the empty places of the last lane. */
    fun at(column: Int, row: Int): T? = if (sideways) lanes.getOrNull(column)?.getOrNull(row) else lanes.getOrNull(row)?.getOrNull(column)

    companion object {
        /** A wall about as wide as [aspect] times its height; covers without a tone (not measured, or unreadable) come last. */
        fun <T> of(items: List<T>, aspect: Float, toneOf: (T) -> CoverTone?): CoverWall<T> {
            val sideways = aspect > 1f
            if (items.isEmpty()) return CoverWall(emptyList(), sideways, 0)
            val across = ceil(sqrt(items.size * (if (sideways) 1 / aspect else aspect))).toInt().coerceIn(1, items.size)
            val toned = items.mapNotNull { item -> toneOf(item)?.let { item to it } }.sortedWith(compareBy(CoverTone.ORDER) { it.second })
            val colored = toned.filter { it.second.isColored }
            val neutral = toned.drop(colored.size)
            // The coloured lane left short is completed with the lightest of the others, so there is no hole in the middle of the wall.
            val fill = if (colored.size % across == 0) 0 else across - colored.size % across
            val lanes = (colored + neutral.take(fill)).chunked(across).map { lane -> lane.sortedByDescending { it.second.lightness } } + neutral.drop(fill).chunked(across)
            val untoned = items.filter { toneOf(it) == null }
            return CoverWall((lanes.flatten().map { it.first } + untoned).chunked(across), sideways, across)
        }
    }
}
