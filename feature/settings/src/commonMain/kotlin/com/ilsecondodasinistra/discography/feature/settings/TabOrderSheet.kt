package com.ilsecondodasinistra.discography.feature.settings

import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_stats
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_statistics
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_spending
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_random
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_overview
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_order_hint
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_order
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_hidden
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_drag
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_collection
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_order_reset
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_tracklist
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_radar
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_timing
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_purchase
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_order_hint
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_order
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_my_copy
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_listening
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_edition
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_credits
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ilsecondodasinistra.discography.core.model.DetailBlock
import com.ilsecondodasinistra.discography.core.model.HomeTab

private val RowHeight = 60.dp

internal val HomeTab.title: StringResource
    get() = when (this) {
        HomeTab.Collection -> Res.string.feature_settings_tab_collection
        HomeTab.Random -> Res.string.feature_settings_tab_random
        HomeTab.Stats -> Res.string.feature_settings_tab_stats
        HomeTab.Spending -> Res.string.feature_settings_tab_spending
        HomeTab.Overview -> Res.string.feature_settings_tab_overview
        HomeTab.Statistics -> Res.string.feature_settings_tab_statistics
    }

internal val DetailBlock.title: StringResource
    get() = when (this) {
        DetailBlock.MyCopy -> Res.string.feature_settings_detail_my_copy
        DetailBlock.Tracklist -> Res.string.feature_settings_detail_tracklist
        DetailBlock.Purchase -> Res.string.feature_settings_detail_purchase
        DetailBlock.Listening -> Res.string.feature_settings_detail_listening
        DetailBlock.Timing -> Res.string.feature_settings_detail_timing
        DetailBlock.Radar -> Res.string.feature_settings_detail_radar
        DetailBlock.Credits -> Res.string.feature_settings_detail_credits
        DetailBlock.Edition -> Res.string.feature_settings_detail_edition
    }

/** The home tabs top to bottom = left to right in the bar: drag the handle to move one. Hidden tabs can be ordered too. */
@Composable
internal fun TabOrderSheet(
    order: List<HomeTab>,
    hidden: Set<HomeTab>,
    onChange: (List<HomeTab>) -> Unit,
    onDismiss: () -> Unit,
) = OrderSheet(
    title = stringResource(Res.string.feature_settings_tab_order),
    hint = stringResource(Res.string.feature_settings_tab_order_hint),
    order = order,
    label = { stringResource(it.title) },
    hidden = hidden,
    onChange = onChange,
    onDismiss = onDismiss,
)

/** The blocks of a record's detail page, top to bottom. */
@Composable
internal fun DetailOrderSheet(
    order: List<DetailBlock>,
    onChange: (List<DetailBlock>) -> Unit,
    onDismiss: () -> Unit,
) = OrderSheet(
    title = stringResource(Res.string.feature_settings_detail_order),
    hint = stringResource(Res.string.feature_settings_detail_order_hint),
    order = order,
    label = { stringResource(it.title) },
    onChange = onChange,
    onDismiss = onDismiss,
    defaultOrder = DetailBlock.entries,
)

/** A list to reorder: drag the handle to move one item. [hidden] items are dimmed (they are still ordered). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T : Any> OrderSheet(
    title: String,
    hint: String,
    order: List<T>,
    label: @Composable (T) -> String,
    onChange: (List<T>) -> Unit,
    onDismiss: () -> Unit,
    hidden: Set<T> = emptySet(),
    /** When given, a button puts the items back in this order. */
    defaultOrder: List<T>? = null,
) {
    val items = remember { mutableStateListOf<T>().apply { addAll(order) } }
    var dragging by remember { mutableStateOf<T?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Text(
                hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            items.forEach { tab -> key(tab) {
                val isDragging = dragging == tab
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(RowHeight)
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragging) offset else 0f }
                        .then(if (isDragging) Modifier.shadow(6.dp) else Modifier)
                        .background(if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(
                        Icons.Rounded.DragHandle,
                        contentDescription = stringResource(Res.string.feature_settings_tab_drag, label(tab)),
                        modifier = Modifier
                            .size(28.dp)
                            .pointerInput(tab) {
                                detectDragGestures(
                                    onDragStart = { dragging = tab; offset = 0f },
                                    onDragEnd = { dragging = null; offset = 0f; onChange(items.toList()) },
                                    onDragCancel = { dragging = null; offset = 0f; onChange(items.toList()) },
                                ) { change, amount ->
                                    change.consume()
                                    offset += amount.y
                                    val index = items.indexOf(tab)
                                    val to = when {
                                        offset > rowPx / 2 && index < items.lastIndex -> index + 1
                                        offset < -rowPx / 2 && index > 0 -> index - 1
                                        else -> index
                                    }
                                    if (to != index) {
                                        items.add(to, items.removeAt(index))
                                        offset -= (to - index) * rowPx
                                    }
                                }
                            },
                    )
                    Column(Modifier.weight(1f).alpha(if (tab in hidden) 0.5f else 1f)) {
                        Text(label(tab), style = MaterialTheme.typography.bodyLarge)
                        if (tab in hidden) {
                            Text(
                                stringResource(Res.string.feature_settings_tab_hidden),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } }
            if (defaultOrder != null) {
                TextButton(
                    onClick = {
                        items.clear()
                        items.addAll(defaultOrder)
                        onChange(items.toList())
                    },
                    enabled = items.toList() != defaultOrder,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) { Text(stringResource(Res.string.feature_settings_order_reset)) }
            }
        }
    }
}
