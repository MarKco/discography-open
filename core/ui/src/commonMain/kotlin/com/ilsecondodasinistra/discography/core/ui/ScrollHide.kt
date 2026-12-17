package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

/**
 * Whether a floating button is shown, following the direction the page is scrolled: scrolling down (the content moves up) hides it, scrolling back up
 * brings it back. Put [connection] on a parent of the scrolling content (`Modifier.nestedScroll(hide.connection)`); it never consumes anything.
 * Tiny movements (the tail of a fling) don't flip it.
 */
@Stable
class ScrollHide {
    var visible by mutableStateOf(true)
        private set

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < -THRESHOLD) visible = false else if (available.y > THRESHOLD) visible = true
            return Offset.Zero
        }
    }

    /** Brings the button back (a new record on the page). */
    fun show() {
        visible = true
    }

    private companion object {
        const val THRESHOLD = 4f
    }
}

@Composable
fun rememberScrollHide(): ScrollHide = remember { ScrollHide() }
