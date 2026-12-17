package com.ilsecondodasinistra.discography.feature.detail

import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class DetailKey(val recordKey: String) : NavKey

@Serializable
data class GalleryKey(val recordKey: String, val initialIndex: Int) : NavKey

/** The lyrics of one track, or of the whole album when [position] is null. */
@Serializable
data class LyricsKey(val recordKey: String, val position: String? = null, val line: Int? = null) : NavKey

/** The search in the lyrics of the whole collection, starting from [query]. */
@Serializable
data class LyricsSearchKey(val query: String = "") : NavKey

/** [onRecordClick] opens the record's page (tap on the cover); [onOpen] opens the lyrics of a song at a line (the screens of this module don't know the back stack). */
fun EntryProviderScope<NavKey>.lyricsSearchEntry(onBack: () -> Unit, onRecordClick: (String) -> Unit, onOpen: (recordKey: String, position: String, line: Int) -> Unit) {
    entry<LyricsSearchKey> { key ->
        LyricsSearchScreen(koinViewModel<LyricsSearchViewModel>(parameters = { parametersOf(key.query) }), onBack, onRecordClick, onOpen)
    }
}

fun EntryProviderScope<NavKey>.detailEntries(
    onBack: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onRecordClick: (String) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onImageClick: (recordKey: String, index: Int) -> Unit,
    /** The key is in the back stack but not on top: the screen is left for a deeper one, not for a way back. */
    isCovered: (NavKey) -> Boolean = { false },
) {
    entry<DetailKey> { key ->
        DetailScreen(
            covered = isCovered(key),
            viewModel = koinViewModel<DetailViewModel>(parameters = { parametersOf(key.recordKey) }),
            onBack = onBack,
            onArtistClick = onArtistClick,
            onRecordClick = onRecordClick,
            onSeparationClick = onSeparationClick,
            onImageClick = { index -> onImageClick(key.recordKey, index) },
        )
    }
    entry<LyricsKey> { key ->
        LyricsScreen(
            viewModel = koinViewModel<LyricsViewModel>(parameters = { parametersOf(key.recordKey) }),
            position = key.position,
            startLine = key.line,
            onBack = onBack,
        )
    }
    entry<GalleryKey> { key ->
        GalleryScreen(
            viewModel = koinViewModel<DetailViewModel>(parameters = { parametersOf(key.recordKey) }),
            initialIndex = key.initialIndex,
            onBack = onBack,
        )
    }
}
