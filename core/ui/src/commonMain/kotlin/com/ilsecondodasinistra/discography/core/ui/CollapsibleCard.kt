package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_expand
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_configure_tiles
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_collapse
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle

/**
 * A statistics card whose body folds away when its title is tapped. [id] must be stable and unique across the app
 * ("spending.trend"): whether the card is folded is remembered (and goes into the backup).
 */
@Composable
fun CollapsibleCard(
    id: String,
    title: String,
    defaultCollapsed: Boolean = false,
    titleColor: Color = Color.Unspecified,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    /** Left and right margin of the card: 0 where the page already has its own gutter. */
    horizontalMargin: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ui = LocalNowPlaying.current
    // The saved set holds folded ids; a card that starts folded is saved the other way round, as "+id" once opened.
    val key = if (defaultCollapsed) "+$id" else id
    val collapsed = (key in ui.collapsedCards) != defaultCollapsed
    CollapsibleCard(title, collapsed, { ui.actions.setCardCollapsed(key, it != defaultCollapsed) }, titleColor, trailing, horizontalMargin, content)
}

/**
 * The stateless card: [collapsed] and [onCollapsed] are up to the caller. [titleColor] defaults to the primary colour,
 * [trailing] (a count, an edit button) sits between the title and the chevron.
 */
@Composable
fun CollapsibleCard(
    title: String,
    collapsed: Boolean,
    onCollapsed: (Boolean) -> Unit,
    titleColor: Color = Color.Unspecified,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    horizontalMargin: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalMargin).padding(top = 16.dp).animateContentSize(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
    ) {
        Column {
            CollapsibleHeader(title, collapsed, onCollapsed, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), titleColor, trailing)
            AnimatedVisibility(!collapsed) {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) { content() }
            }
        }
    }
}

/**
 * A block without a card behind it (the KPI tiles, which are cards themselves) with a foldable title row, remembered
 * like [CollapsibleCard].
 */
@Composable
fun CollapsibleSection(
    id: String,
    title: String,
    onConfigure: (() -> Unit)? = null,
    /** Left and right margin of the title row (36 dp lines it up with the tiles of a full-width page). */
    titlePadding: Dp = 36.dp,
    /** The figures of the section include the Last.fm listens: the title row says so with their mark. */
    streaming: Boolean = false,
    /** The streaming is left out of this section now (the mark is grey); a tap on the mark ([onStreamingToggle]) switches it. */
    streamingOff: Boolean = false,
    onStreamingToggle: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ui = LocalNowPlaying.current
    val collapsed = id in ui.collapsedCards
    Column(Modifier.fillMaxWidth().padding(top = 16.dp).animateContentSize()) {
        CollapsibleHeader(
            title, collapsed, { ui.actions.setCardCollapsed(id, it) },
            // The gear is 32 dp tall, so the row has no vertical padding to keep the section where it was.
            Modifier.padding(horizontal = titlePadding, vertical = if (onConfigure != null) 2.dp else 8.dp),
            trailing = if (onConfigure != null || streaming) {
                {
                    if (streaming) StreamingIncludedMark(Modifier.padding(end = if (onConfigure != null) 4.dp else 0.dp), streamingOff, onStreamingToggle)
                    onConfigure?.let { configure ->
                        IconButton(configure, Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = stringResource(Res.string.core_ui_configure_tiles),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            } else null,
        )
        AnimatedVisibility(!collapsed) { Column { content() } }
    }
}

@Composable
private fun CollapsibleHeader(
    title: String,
    collapsed: Boolean,
    onCollapsed: (Boolean) -> Unit,
    padding: Modifier,
    titleColor: Color = Color.Unspecified,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().clickable { onCollapsed(!collapsed) }.then(padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title.uppercase(),
            style = OverlineStyle,
            color = titleColor.takeOrElse { MaterialTheme.colorScheme.primary },
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke(this)
        // Room between what sits in the title row (the Last.fm mark) and the chevron.
        if (trailing != null) Spacer(Modifier.width(12.dp))
        val angle by animateFloatAsState(if (collapsed) -90f else 0f, label = "chevron")
        Icon(
            Icons.Rounded.ExpandMore,
            contentDescription = stringResource(if (collapsed) Res.string.core_ui_expand else Res.string.core_ui_collapse),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(angle),
        )
    }
}
