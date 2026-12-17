package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** Shows the list filtered on a genre or style (the chips of the detail); provided at the root, so no page threads a callback. */
class GenreLinks(val show: (genreOrStyle: String) -> Unit)

val LocalGenreLinks = staticCompositionLocalOf<GenreLinks?> { null }
