package com.ilsecondodasinistra.discography

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun StateFlow<Boolean>.collectAsStateValue(): Boolean {
    val value by collectAsStateWithLifecycle()
    return value
}
