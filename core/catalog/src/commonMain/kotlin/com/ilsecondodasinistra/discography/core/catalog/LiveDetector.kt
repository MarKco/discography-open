package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.LiveState

/**
 * Whether a record is a live recording. Discogs has no such flag, so three sources are weighed (the importer and the app share this):
 * a hand-made override, the secondary types of the MusicBrainz release group of the master (the reliable one), and as a last
 * resort what the title, the notes and the track titles say. Only a person can say [LiveState.Partial].
 */
object LiveDetector {
    private val TITLE = Regex("""\b(live|unplugged|in concert|in concerto|dal vivo|en vivo)\b""", RegexOption.IGNORE_CASE)
    private val NOTES = Regex("""\brecorded live\b|\blive album\b""", RegexOption.IGNORE_CASE)
    private val LIVE_TRACK = Regex("""\((live|dal vivo)\b|\[live\b|\blive (at|in|from|on)\b| - live\b""", RegexOption.IGNORE_CASE)

    /** [LiveState.Live] when MusicBrainz lists "Live" among the secondary types of the release group, else [LiveState.None]. */
    fun fromMusicBrainz(secondaryTypes: List<String>): LiveState =
        if (secondaryTypes.any { it.equals("Live", ignoreCase = true) }) LiveState.Live else LiveState.None

    /** The guess from the words alone: a title with "live", "unplugged"…, notes saying "recorded live", or at least half of (and not fewer than 3) the tracks marked live. */
    fun fromHeuristic(title: String, releaseNotes: String? = null, trackTitles: List<String> = emptyList()): LiveState {
        if (TITLE.containsMatchIn(title)) return LiveState.Live
        if (releaseNotes != null && NOTES.containsMatchIn(releaseNotes)) return LiveState.Live
        val live = trackTitles.count { LIVE_TRACK.containsMatchIn(it) }
        return if (live >= 3 && live * 2 >= trackTitles.size) LiveState.Live else LiveState.None
    }

    /**
     * What to keep: the [override] when there is one, else MusicBrainz ([brainzTypes], null = it doesn't know this record: no master,
     * not linked, unreachable; when it knows, "not live" is an answer too), else the [heuristic].
     */
    fun resolve(override: LiveState?, brainzTypes: List<String>?, heuristic: LiveState): LiveState =
        override ?: brainzTypes?.let(::fromMusicBrainz) ?: heuristic
}
