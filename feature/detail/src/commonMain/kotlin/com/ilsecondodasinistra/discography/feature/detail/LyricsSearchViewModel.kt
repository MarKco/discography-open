package com.ilsecondodasinistra.discography.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.LyricsRepository
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.TrackType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One song whose lyrics contain the words searched: [line] is the line where they are found, with the one after it. */
data class LyricsResult(
    val record: RecordSummary,
    val position: String,
    val trackTitle: String,
    val lineIndex: Int,
    val line: String,
    val nextLine: String?,
)

/** [searching] = a search is running or about to (shown at once while typing), [preparing] = the index of all the lyrics is still being built (first time only). */
data class LyricsSearchUi(val query: String, val searching: Boolean, val results: List<LyricsResult>, val preparing: Boolean = false)

private const val MIN_LETTERS = 3

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class LyricsSearchViewModel(
    initialQuery: String,
    private val repository: CollectionRepository,
    private val lyrics: LyricsRepository,
) : ViewModel() {
    private val query = MutableStateFlow(initialQuery)
    private val state = MutableStateFlow(LyricsSearchUi(initialQuery, searching = initialQuery.trim().length >= MIN_LETTERS, results = emptyList(), preparing = true))
    val ui: StateFlow<LyricsSearchUi> = state.asStateFlow()

    private var byRelease: Map<Long, RecordSummary>? = null
    private val titles = HashMap<Long, Map<String, String>>()

    /** Called at every letter: the screen answers at once (the bar), the search itself follows after a very short pause. */
    fun setQuery(text: String) {
        val enough = text.trim().length >= MIN_LETTERS
        state.update { it.copy(query = text, searching = enough, results = if (enough) it.results else emptyList()) }
        query.value = text
    }

    init {
        viewModelScope.launch {
            withContext(Dispatchers.Default) { lyrics.warmUp() }
            state.update { it.copy(preparing = false) }
        }
        viewModelScope.launch {
            query.debounce(120).collectLatest { q ->
                if (q.trim().length < MIN_LETTERS) {
                    state.update { it.copy(searching = false, results = emptyList()) }
                    return@collectLatest
                }
                val found = withContext(Dispatchers.Default) { results(q) }
                // Only if the query is still the one answered (a new letter already started the next search).
                state.update { if (query.value == q) it.copy(searching = false, results = found) else it }
            }
        }
    }

    private suspend fun results(q: String): List<LyricsResult> {
        val hits = lyrics.search(q)
        val records = byRelease ?: repository.observeSummaries().first().groupBy { it.releaseId }.mapValues { it.value.first() }.also { byRelease = it }
        return hits.mapNotNull { hit ->
            val record = records[hit.releaseId] ?: return@mapNotNull null
            val track = lyrics.of(hit.releaseId)[hit.position] ?: return@mapNotNull null
            val titleOf = titles.getOrPut(hit.releaseId) {
                repository.observeRecord(record.key).first()?.tracklist.orEmpty().filter { it.type == TrackType.Track }.associate { it.position to it.title }
            }
            LyricsResult(record, hit.position, titleOf[hit.position].orEmpty(), hit.line, track.lines.getOrNull(hit.line)?.text.orEmpty(), track.lines.getOrNull(hit.line + 1)?.text?.takeIf { it.isNotBlank() })
        }
    }
}
