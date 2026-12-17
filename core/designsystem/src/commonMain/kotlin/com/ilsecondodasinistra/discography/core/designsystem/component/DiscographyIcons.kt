package com.ilsecondodasinistra.discography.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The app logo (a 33 rpm record), full color. */
@Composable
fun VinylLogo(modifier: Modifier = Modifier, size: Dp = 32.dp) {
    VinylDisc(modifier = modifier.size(size))
}
