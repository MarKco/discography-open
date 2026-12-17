package com.ilsecondodasinistra.discography.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/** No dynamic colors on the desktop: the fallback palette is used. */
@Composable
internal actual fun platformColorScheme(darkTheme: Boolean): ColorScheme? = null
