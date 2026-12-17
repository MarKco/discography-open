package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_country_world
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_country_unknown
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_country_europe
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import java.util.Locale

/** An ISO country code ("GB", MusicBrainz "XE" = Europe, "XW" = worldwide) in Italian. */
@Composable
fun isoCountryLabel(code: String): String = when (code) {
    "XE" -> stringResource(Res.string.core_ui_country_europe)
    "XW" -> stringResource(Res.string.core_ui_country_world)
    "XU" -> stringResource(Res.string.core_ui_country_unknown)
    else -> Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.ITALIAN).takeIf { it.isNotBlank() && it != code } ?: code
}
