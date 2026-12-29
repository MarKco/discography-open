package com.ilsecondodasinistra.discography.core.model

/** Where a link into the app (widget tap, launcher shortcut, notification) asks to go. Android builds and parses the intents; the shell only acts on this. */
sealed interface DeepLinkTarget {
    data class Record(val key: String) : DeepLinkTarget
    data class Artist(val id: Long) : DeepLinkTarget
    data object Home : DeepLinkTarget

    /** A page's timeline of covers full screen; [kind] is the one of `TimelineKind` ("collection", "spending", "listening"). */
    data class Timeline(val kind: String) : DeepLinkTarget
    data object Stats : DeepLinkTarget

    /** "Andamento nel tempo" full screen. */
    data object Trend : DeepLinkTarget

    /** "Il tuo anno in vinile" in screens; [slide] opens it still on that one (used to look at it). */
    data class VinylStory(val span: StorySpan, val slide: Int? = null) : DeepLinkTarget

    /** The wall of covers by colour, with the whole collection. */
    data object Wall : DeepLinkTarget

    /** The Settings screen. */
    data object Settings : DeepLinkTarget

    /** Home with this tab selected (the launcher shortcuts "Collezione" and "Random"). */
    data class Tab(val tab: HomeTab) : DeepLinkTarget

    /** The quiz; [start] = a round starts at once with the last settings (the launcher shortcut "Indovina"). */
    data class Quiz(val start: Boolean = false) : DeepLinkTarget

    /** "Riconosci il disco": the app opens and starts listening (the launcher shortcut and the widget "Riconosci"). */
    data object Recognize : DeepLinkTarget

    /** A listening path starting from [release], with the filters and the radar open (used to look at the screen on the desktop). */
    data class Path(val release: Long) : DeepLinkTarget

    /** The radar of a record full screen. */
    data class Radar(val release: Long) : DeepLinkTarget

    /** The lyrics of a record: one track ([position]) or the whole album (null). */
    data class Lyrics(val key: String, val position: String? = null) : DeepLinkTarget
}
