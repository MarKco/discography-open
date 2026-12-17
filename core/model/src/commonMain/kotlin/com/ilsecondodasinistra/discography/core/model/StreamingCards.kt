package com.ilsecondodasinistra.discography.core.model

/**
 * Which cards of "Ascolti" count the Last.fm listens. The switch of the page decides for all of them ([global]); a card can differ, and the choice is kept in the remembered
 * toggles (`radarCards`: per device, in backups) as one id per card: `stats.<card>.nostream` = without Last.fm while the switch is on, `stats.<card>.stream` = with Last.fm
 * while the switch is off. A card that follows the switch has neither. Touching the switch itself clears them all. Pure.
 */
object StreamingCards {
    private const val PREFIX = "stats."
    private const val OFF = ".nostream"
    private const val ON = ".stream"

    /** The id (in the remembered toggles) of "card [card] leaves Last.fm out while the switch is on". */
    fun offId(card: String) = "$PREFIX$card$OFF"

    /** The id of "card [card] counts Last.fm while the switch is off". */
    fun onId(card: String) = "$PREFIX$card$ON"

    private fun cardsEnding(toggles: Set<String>, suffix: String): Set<String> =
        toggles.mapNotNull { id -> id.takeIf { it.startsWith(PREFIX) && it.endsWith(suffix) }?.removePrefix(PREFIX)?.removeSuffix(suffix) }.toSet()

    /** The cards that differ from the switch: with it on, the ones that leave Last.fm out; with it off, the ones that count it. */
    fun differing(global: Boolean, toggles: Set<String>): Set<String> = cardsEnding(toggles, if (global) OFF else ON)

    /** Whether the card [card] counts the Last.fm listens now. */
    fun enabledFor(card: String, global: Boolean, toggles: Set<String>): Boolean =
        if (global) offId(card) !in toggles else onId(card) in toggles

    /** Some card counts Last.fm although the switch is off: its history has to be there (and kept fresh). */
    fun anyOn(toggles: Set<String>): Boolean = cardsEnding(toggles, ON).isNotEmpty()

    /** Every id of this kind in [toggles], to clear them when the switch is touched. */
    fun ids(toggles: Set<String>): Set<String> = toggles.filterTo(HashSet()) { it.startsWith(PREFIX) && (it.endsWith(OFF) || it.endsWith(ON)) }
}
