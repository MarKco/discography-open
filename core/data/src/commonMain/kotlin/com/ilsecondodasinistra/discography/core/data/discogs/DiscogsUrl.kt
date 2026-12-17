package com.ilsecondodasinistra.discography.core.data.discogs

/** A Discogs page that points to a release: a release itself, or a master (resolved to its main release). */
sealed interface DiscogsRef {
    val id: Long

    data class Release(override val id: Long) : DiscogsRef
    data class Master(override val id: Long) : DiscogsRef

    companion object {
        private val URL = Regex("""discogs\.com/(?:[a-z]{2}(?:-[A-Za-z]{2})?/)?(release|master)/(\d+)""", RegexOption.IGNORE_CASE)

        /** Finds the first Discogs release/master link in [text] (a pasted URL or a shared message). */
        fun parse(text: String): DiscogsRef? {
            val match = URL.find(text) ?: return null
            val id = match.groupValues[2].toLongOrNull() ?: return null
            return if (match.groupValues[1].equals("master", ignoreCase = true)) Master(id) else Release(id)
        }
    }
}
