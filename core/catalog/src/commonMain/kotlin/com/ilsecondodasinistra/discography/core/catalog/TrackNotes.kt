package com.ilsecondodasinistra.discography.core.catalog

import kotlinx.serialization.Serializable

/**
 * An annotation of Genius on a song (its "notes"): [fragment] is the piece of the lyrics it comments on ("" = a note on the whole song or on a
 * part whose text is a heading like "[Chorus]"), [text] the note without markup, [votes] how many people upvoted it, [verified] = written or approved by the artist, [description] = the song's own description (the "About" box of Genius), not a comment on a verse.
 */
@Serializable
data class TrackNote(val fragment: String = "", val text: String, val votes: Int = 0, val verified: Boolean = false, val description: Boolean = false)
