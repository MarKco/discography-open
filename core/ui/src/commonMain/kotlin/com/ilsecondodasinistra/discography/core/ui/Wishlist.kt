package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_wishlist_removed
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_wishlist_remove
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_wishlist_added
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_wishlist_add
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import com.ilsecondodasinistra.discography.core.designsystem.component.glass
import com.ilsecondodasinistra.discography.core.model.WishlistEntry
import dev.chrisbanes.haze.HazeState

/** Wish-listening as the screens see it, provided once at the app root. */
@Immutable
data class WishlistUi(
    /** The setting: off hides every button (the entries stay saved). */
    val enabled: Boolean = false,
    /** Releases on the list. */
    val releaseIds: Set<Long> = emptySet(),
    /** Draw the little bookmark on the covers of the releases on the list (off inside the list itself). */
    val badges: Boolean = true,
    val actions: WishlistActions = WishlistActions.None,
) {
    operator fun contains(releaseId: Long) = releaseId in releaseIds
}

interface WishlistActions {
    fun add(releaseId: Long)
    fun remove(releaseId: Long)

    /** Puts back entries removed by mistake, with their original dates. */
    fun restore(entries: List<WishlistEntry>)

    /** "Svuota". */
    fun clear()

    object None : WishlistActions {
        override fun add(releaseId: Long) = Unit
        override fun remove(releaseId: Long) = Unit
        override fun restore(entries: List<WishlistEntry>) = Unit
        override fun clear() = Unit
    }
}

/** Changes quite often (each add and remove): not static, so only what reads it recomposes. */
val LocalWishlist = compositionLocalOf { WishlistUi() }

/** Adds [releaseId] to Wish-listening, or removes it when it is there; tells so with a toast. Returns what to call on a tap. */
@Composable
fun rememberWishlistToggle(releaseId: Long): () -> Unit {
    val ui = LocalWishlist.current
    val show = rememberMessageShower()
    val on = releaseId in ui
    val message = stringResource(if (on) Res.string.core_ui_wishlist_removed else Res.string.core_ui_wishlist_added)
    return {
        if (on) ui.actions.remove(releaseId) else ui.actions.add(releaseId)
        show(message)
    }
}

/** The bookmark on the top bar of the detail and Random: filled when the record is on the list. Nothing when the setting is off. */
@Composable
fun WishlistButton(releaseId: Long, modifier: Modifier = Modifier, haze: HazeState? = LocalHazeState.current) {
    val ui = LocalWishlist.current
    if (!ui.enabled) return
    val on = releaseId in ui
    val toggle = rememberWishlistToggle(releaseId)
    // No blur over a spinning disc: it would be drawn again every frame.
    val playing = rememberIsPlaying(releaseId)
    FilledTonalIconButton(
        onClick = toggle,
        modifier = modifier.size(44.dp).clip(CircleShape).glass(haze, blur = !playing),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (haze != null) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Icon(
            if (on) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            contentDescription = stringResource(if (on) Res.string.core_ui_wishlist_remove else Res.string.core_ui_wishlist_add),
            tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** The little bookmark in the corner of a cover whose release is on the list; scales with the cover. */
@Composable
fun WishlistBadge(releaseId: Long, modifier: Modifier = Modifier) {
    val ui = LocalWishlist.current
    if (!ui.enabled || !ui.badges || releaseId !in ui) return
    BoxWithConstraints(modifier) {
        val size: Dp = (minOf(maxWidth, maxHeight) * 0.2f).coerceIn(14.dp, 28.dp)
        androidx.compose.foundation.layout.Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(size * 0.15f)
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Bookmark, null, Modifier.size(size * 0.66f), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
