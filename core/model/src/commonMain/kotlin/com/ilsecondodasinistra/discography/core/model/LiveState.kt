package com.ilsecondodasinistra.discography.core.model

/**
 * Whether a record is a live recording. [Partial] = a studio record with live parts (or the other way round, e.g. Ummagumma):
 * only a person says so, MusicBrainz and the heuristics only know live / not live.
 */
enum class LiveState {
    None, Partial, Live;

    companion object {
        /** The state saved under [name]; [None] for anything unknown (a newer file, an empty value). */
        fun of(name: String?): LiveState = entries.firstOrNull { it.name == name } ?: None
    }
}
