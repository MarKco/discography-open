package com.ilsecondodasinistra.discography.core.catalog

import kotlinx.serialization.Serializable

/**
 * The Italian translations of one track, laid over the lyrics the app shows (`catalog/translations/<releaseId>.json`: position → this, written by
 * `tools/translations/build_translation.py` from translation documents and blog posts).
 *
 * [original], when present, is the translator's own text of the song, to be used AS the lyrics of the track (the catalog had none, or someone else's:
 * LRCLIB has wrong entries). [versions] are the translations of the track, one per translator (there may be several: the reader chooses).
 */
@Serializable
data class TrackTranslationDto(val original: String? = null, val versions: List<TranslationVersionDto> = emptyList())

/** One translator's version: [label] names the source (shown in the selector), [title] is the translated title, [chunks] say which lines of the lyrics each passage translates, [notes] are the notes of the whole song. */
@Serializable
data class TranslationVersionDto(
    val label: String = "",
    val title: String = "",
    val chunks: List<TranslationChunkDto> = emptyList(),
    val notes: List<TranslatorNoteDto> = emptyList(),
    /** The text this translation was made from does not fit the lyrics line by line (a shorter or longer recording): the app warns above it. */
    val approximate: Boolean = false,
)

/** The lines `from` … `from + n - 1` of the lyrics are translated by [it] (one or more Italian lines). */
@Serializable
data class TranslationChunkDto(val from: Int, val n: Int = 1, val it: List<String>, val notes: List<TranslatorNoteDto> = emptyList())

/** A note of the translator: [on] = the words it comments on ("" = none in particular), [text] = the note. */
@Serializable
data class TranslatorNoteDto(val on: String = "", val text: String)
