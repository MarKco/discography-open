package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_partial
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_now
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_none
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_badge_partial
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_badge
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_auto
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_close
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.RecordSummary

/** A person's corrections to "live" as the screens see them, provided once at the app root. */
@Immutable
data class LiveUi(
    /** Release → what a person decided (wins over the catalog); a release without an entry is "automatic". */
    val corrections: Map<Long, LiveState> = emptyMap(),
    val actions: LiveActions = LiveActions.None,
)

interface LiveActions {
    /** [state] null = automatic again. */
    fun set(releaseId: Long, state: LiveState?)

    object None : LiveActions {
        override fun set(releaseId: Long, state: LiveState?) = Unit
    }
}

val LocalLive = compositionLocalOf { LiveUi() }

/** "Live" / "In parte live" / "Non live". */
@Composable
fun LiveState.label(): String = stringResource(
    when (this) {
        LiveState.Live -> Res.string.core_ui_live
        LiveState.Partial -> Res.string.core_ui_live_partial
        LiveState.None -> Res.string.core_ui_live_none
    },
)

/**
 * The little "LIVE" label in the top-start corner of a cover (after the Wish-listening bookmark when there is one), as a pane of frosted glass
 * that follows what is under it (see [LiveGlass] and [rememberCornerBrightness]). Nothing for a studio record or when the setting is off.
 * It is not a real blur (one per cover, redrawn while a disc spins): the sheen does the job. Scales with the cover.
 */
@Composable
fun LiveBadge(record: RecordSummary, modifier: Modifier = Modifier) {
    if (!LocalNowPlaying.current.liveBadge || record.live == LiveState.None) return
    val wishlist = LocalWishlist.current
    val bookmarked = wishlist.enabled && wishlist.badges && record.releaseId in wishlist
    // 0 = dark cover (white text), 1 = light cover (dark text); the pane fades from one to the other when the cover is measured.
    val corner = rememberCornerBrightness(record.cover?.thumbPath)
    val light by animateFloatAsState(if (corner != null && corner > LIGHT_CORNER) 1f else 0f, tween(250), label = "liveLight")
    BoxWithConstraints(modifier) {
        // Same size and margin as the bookmark: the label sits right of it.
        val size = (minOf(maxWidth, maxHeight) * 0.2f).coerceIn(14.dp, 28.dp)
        val margin = size * 0.15f
        LiveGlass(
            partial = record.live == LiveState.Partial,
            height = size,
            light = light,
            modifier = Modifier.align(Alignment.TopStart).padding(start = margin + if (bookmarked) size + margin else 0.dp, top = margin),
        )
    }
}

/**
 * The "LIVE" / "LIVE ½" label next to the title of the detail, same glass as the cover badge but over the page: pale pane and dark text on a
 * light theme, dark pane and white text on a dark one, with a hairline edge to hold it. A tap calls [onClick] (the detail opens [LiveDialog]).
 * Nothing for a studio record. Shown whatever the setting of the cover badge says: it is the record's own tag.
 */
@Composable
fun LiveTag(state: LiveState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (state == LiveState.None) return
    val onLightPage = MaterialTheme.colorScheme.background.luminance() > 0.5f
    LiveGlass(
        partial = state == LiveState.Partial,
        height = 26.dp,
        light = if (onLightPage) 1f else 0f,
        edge = if (onLightPage) Color.Black else Color.White,
        modifier = modifier.clip(RoundedCornerShape(13.dp)).clickable(role = Role.Button, onClick = onClick),
    )
}

/**
 * The glass label itself. [light] 0 = over something dark: a dark tint under a white sheen, white text with a soft shadow; 1 = over something
 * light: a milky white pane with dark text; in between while it fades. [edge] colours the hairline around it (white on covers). "LIVE ½" is the
 * same pane, fainter, for a record that is only partly live.
 */
@Composable
private fun LiveGlass(partial: Boolean, height: Dp, light: Float, modifier: Modifier = Modifier, edge: Color = Color.White) {
    val shape = RoundedCornerShape(height / 2)
    val text = (height.value * 0.44f).sp
    val strength = if (partial) 0.6f else 1f
    val ink = lerp(Color.White, Color(0xFF14110F), light)
    androidx.compose.foundation.layout.Box(
        modifier
            .height(height)
            .clip(shape)
            // Dark tint for contrast on a dark surface, milky white on a light one, then the sheen: lighter at the top, like light on glass.
            .background(Color.Black.copy(alpha = 0.26f * strength * (1f - light)))
            .background(Color.White.copy(alpha = 0.46f * strength * light))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.36f * strength), Color.White.copy(alpha = 0.08f * strength))))
            .border(
                BorderStroke(0.8.dp, Brush.linearGradient(listOf(edge.copy(alpha = (if (edge == Color.White) 0.85f else 0.28f) * strength), edge.copy(alpha = 0.14f)))),
                shape,
            )
            .padding(horizontal = height * 0.32f),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(if (partial) Res.string.core_ui_live_badge_partial else Res.string.core_ui_live_badge),
            style = TextStyle(
                fontSize = text, lineHeight = text, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp,
                // A soft shadow on the dark pane lifts the white text; the dark ink on the light pane needs none.
                shadow = Shadow(Color.Black.copy(alpha = 0.5f * (1f - light)), Offset(0f, 1f), 3f),
            ),
            color = ink,
            maxLines = 1,
        )
    }
}

/** A corner brighter than this (0..1) gets the light pane with dark text. */
private const val LIGHT_CORNER = 0.55f

/** Is it a live record? "Automatico" (what the catalog and MusicBrainz say) or a decision: Live, In parte live, Non live. */
@Composable
fun LiveDialog(record: RecordSummary, onDismiss: () -> Unit) {
    val ui = LocalLive.current
    val current = ui.corrections[record.releaseId]
    val options = listOf<Pair<LiveState?, StringResource>>(
        null to Res.string.core_ui_live_auto,
        LiveState.Live to Res.string.core_ui_live,
        LiveState.Partial to Res.string.core_ui_live_partial,
        LiveState.None to Res.string.core_ui_live_none,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.core_ui_live_title)) },
        text = {
            Column {
                Text(
                    stringResource(Res.string.core_ui_live_now, record.live.label()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                options.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = current == value, role = Role.RadioButton) {
                            ui.actions.set(record.releaseId, value)
                            onDismiss()
                        }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = current == value, onClick = null)
                        Text(stringResource(label), modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(Res.string.core_ui_close)) } },
    )
}
