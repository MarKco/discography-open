package com.ilsecondodasinistra.discography.core.model

import java.time.DayOfWeek
import java.time.ZoneId

/** Parts of the day for the per-record chart; the hours are `[from, to)` in local time. */
enum class DayPart(val from: Int, val to: Int) {
    Night(0, 5), Morning(5, 12), Afternoon(12, 18), Evening(18, 22), LateEvening(22, 24);

    val hours: IntRange get() = from until to

    companion object {
        fun of(hour: Int): DayPart = entries.first { hour < it.to }
    }
}

/**
 * When listens happened: the weight of the listens of each weekday (Monday first) and local hour. Built once from the
 * listens; every figure the charts need is derived from it.
 */
class ListeningTiming private constructor(private val cells: Array<FloatArray>) {

    /** Weight of the listens started on [day] in the hour [hour] (0..23). */
    fun cell(day: DayOfWeek, hour: Int): Float = cells[day.ordinal][hour]

    fun day(day: DayOfWeek): Float = cells[day.ordinal].sum()

    fun hour(hour: Int): Float = cells.sumOf { it[hour].toDouble() }.toFloat()

    fun part(part: DayPart): Float = part.hours.sumOf { hour(it).toDouble() }.toFloat()

    val total: Float get() = cells.sumOf { row -> row.sumOf { it.toDouble() } }.toFloat()

    val max: Float get() = cells.maxOf { it.max() }

    val busiestDay: DayOfWeek? get() = DayOfWeek.entries.maxBy { day(it) }.takeIf { day(it) > 0f }

    /** The part of the day with most listens, among those of [day] when given. */
    fun busiestPart(day: DayOfWeek? = null): DayPart? {
        fun weight(part: DayPart) = if (day == null) part(part) else part.hours.sumOf { cell(day, it).toDouble() }.toFloat()
        return DayPart.entries.maxBy { weight(it) }.takeIf { weight(it) > 0f }
    }

    /** The hours of [day] (null = every day) as 24 values. */
    fun hours(day: DayOfWeek?): List<Float> = (0 until 24).map { h -> if (day == null) hour(h) else cell(day, h) }

    companion object {
        fun of(listens: List<Listen>, zone: ZoneId): ListeningTiming {
            val cells = Array(7) { FloatArray(24) }
            listens.forEach {
                val time = it.startTime(zone)
                cells[time.dayOfWeek.ordinal][time.hour] += it.weight
            }
            return ListeningTiming(cells)
        }
    }
}

/** Does [this] listen start on [day] (null = any) within [hours] (null = any)? */
fun Listen.startedAt(zone: ZoneId, day: DayOfWeek?, hours: IntRange?): Boolean {
    val time = startTime(zone)
    return (day == null || time.dayOfWeek == day) && (hours == null || time.hour in hours)
}

/**
 * Weighted listens needed before the "when do you listen" chart is worth showing: [All] unlocks the card, the shorter
 * periods ask for less.
 */
fun StatsPeriod.timingThreshold(): Int = when (this) {
    StatsPeriod.All -> 30
    StatsPeriod.Months12 -> 25
    StatsPeriod.Days30 -> 8
}

/** Weighted listens of one record needed before its "when do you listen" card appears. */
const val RECORD_TIMING_THRESHOLD = 5
