package com.ilsecondodasinistra.discography.feature.addrelease

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsException
import com.ilsecondodasinistra.discography.core.data.discogs.PreparedRelease
import com.ilsecondodasinistra.discography.core.data.discogs.ReleaseAdder
import com.ilsecondodasinistra.discography.core.model.PurchaseEdit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AddPhase { Input, Loading, Preview, Adding }

enum class AddError { NoToken, NoLink, NotFound, RateLimited, Network, Other }

data class AddUiState(
    val text: String = "",
    val phase: AddPhase = AddPhase.Input,
    val release: PreparedRelease? = null,
    val error: AddError? = null,
)

/** [sharedText]: text received from the share sheet (a Discogs link): searched right away. */
class AddReleaseViewModel constructor(
    sharedText: String?,
    private val adder: ReleaseAdder,
) : ViewModel() {

    private val _state = MutableStateFlow(AddUiState(text = sharedText.orEmpty().trim()))
    val state: StateFlow<AddUiState> = _state.asStateFlow()

    private val added = Channel<String>(Channel.BUFFERED)
    /** Key of the record just added. */
    val addedFlow = added.receiveAsFlow()

    init {
        if (!sharedText.isNullOrBlank()) search()
    }

    fun setText(text: String) {
        discardPreview()
        _state.update { AddUiState(text = text) }
        // A pasted link is searched without another tap.
        if (adder.parse(text) != null) search()
    }

    fun search() {
        val current = _state.value
        if (current.phase == AddPhase.Loading || current.phase == AddPhase.Adding) return
        if (!adder.available) return fail(AddError.NoToken)
        val ref = adder.parse(current.text) ?: return fail(AddError.NoLink)
        discardPreview()
        _state.update { it.copy(phase = AddPhase.Loading, release = null, error = null) }
        viewModelScope.launch {
            try {
                val release = adder.prepare(ref)
                _state.update { it.copy(phase = AddPhase.Preview, release = release) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DiscogsException) {
                fail(
                    when (e.reason) {
                        DiscogsException.Reason.NoToken -> AddError.NoToken
                        DiscogsException.Reason.NotFound -> AddError.NotFound
                        DiscogsException.Reason.RateLimited -> AddError.RateLimited
                        DiscogsException.Reason.Network -> AddError.Network
                        DiscogsException.Reason.Server -> AddError.Other
                    },
                )
            } catch (e: Exception) {
                fail(AddError.Other)
            }
        }
    }

    /** [purchase]: what the user entered about the purchase, null when they left the form alone. */
    fun confirm(purchase: PurchaseEdit?) {
        val release = _state.value.release ?: return
        if (_state.value.phase != AddPhase.Preview) return
        _state.update { it.copy(phase = AddPhase.Adding) }
        viewModelScope.launch {
            try {
                added.send(adder.add(release, purchase))
            } catch (e: Exception) {
                _state.update { it.copy(phase = AddPhase.Preview) }
                fail(AddError.Other, keepPreview = true)
            }
        }
    }

    /** Back or "Annulla": throws away what was downloaded for the preview. */
    fun cancel() = discardPreview()

    private fun discardPreview() {
        val release = _state.value.release ?: return
        if (_state.value.phase == AddPhase.Adding) return
        _state.update { it.copy(release = null) }
        viewModelScope.launch { adder.discard(release) }
    }

    private fun fail(error: AddError, keepPreview: Boolean = false) {
        _state.update { it.copy(phase = if (keepPreview) it.phase else AddPhase.Input, error = error) }
    }
}
