package com.ilsecondodasinistra.discography

import com.ilsecondodasinistra.discography.core.model.DeepLinkTarget
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CatalogSeeder
import android.content.Context
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetUpdates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel constructor(
    seeder: CatalogSeeder,
    context: Context,
) : ViewModel() {

    private val _ready = MutableStateFlow(false)

    /** False until the bundled catalog is in the database (only slow on first launch). */
    val ready: StateFlow<Boolean> = _ready

    /** Pending navigation requested by a widget tap. */
    val deepLink = MutableStateFlow<DeepLinkTarget?>(null)

    /** A `.discography` file opened from a file manager, Drive, an attachment… */
    val importRequest = MutableStateFlow<String?>(null)

    /** A link shared from another app (ACTION_SEND text). */
    val addRequest = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            val reseeded = seeder.ensureSeeded()
            _ready.value = true
            if (reseeded) WidgetUpdates.refreshAll(context)
        }
    }
}
