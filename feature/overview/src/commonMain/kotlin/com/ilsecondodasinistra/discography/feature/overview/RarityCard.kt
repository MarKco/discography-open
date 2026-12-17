package com.ilsecondodasinistra.discography.feature.overview

import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_unknown
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_very_rare
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_under_one
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_uncommon
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_scarce
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_rare
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_info_title
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_info_collector
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_info_casual
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_common
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_collector
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_close
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rarity_casual
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.OverviewGroup
import com.ilsecondodasinistra.discography.core.model.Rarity
import com.ilsecondodasinistra.discography.core.model.RarityMode
import com.ilsecondodasinistra.discography.core.model.RarityScale
import com.ilsecondodasinistra.discography.core.ui.SegmentedChoice
import java.text.NumberFormat
import kotlin.math.roundToInt

/** Fixed colours (the dynamic theme has no red/amber/teal): from red for the rarest to teal for the commonest, grey when unknown. */
private fun Rarity.color(unknown: Color) = when (this) {
    Rarity.VeryRare -> Color(0xFFD9534F)
    Rarity.Rare -> Color(0xFFD98A0B)
    Rarity.Scarce -> Color(0xFFC9A21A)
    Rarity.Uncommon -> Color(0xFF9BA32A)
    Rarity.Common -> Color(0xFF2E9E94)
    Rarity.Unknown -> unknown
}

private fun Rarity.label() = when (this) {
    Rarity.VeryRare -> Res.string.feature_overview_rarity_very_rare
    Rarity.Rare -> Res.string.feature_overview_rarity_rare
    Rarity.Scarce -> Res.string.feature_overview_rarity_scarce
    Rarity.Uncommon -> Res.string.feature_overview_rarity_uncommon
    Rarity.Common -> Res.string.feature_overview_rarity_common
    Rarity.Unknown -> Res.string.feature_overview_unknown
}

/**
 * "Rarità": one row per band, the tint behind it as long as its share of the collection. The switch Casual / Collector is [collector]
 * (saved by the screen); the info button explains the thresholds. A tap on a row opens its records ([onGroupClick] with the band's name).
 */
@Composable
internal fun RarityBody(
    groups: List<OverviewGroup>,
    collector: Boolean,
    onCollector: (Boolean) -> Unit,
    onGroupClick: (OverviewGroup, String) -> Unit,
) {
    val number = NumberFormat.getIntegerInstance(italian)
    val total = groups.sumOf { it.records.size }.coerceAtLeast(1)
    val max = groups.maxOfOrNull { it.records.size }?.coerceAtLeast(1) ?: 1
    val mode = if (collector) RarityMode.Collector else RarityMode.Casual
    var info by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            SegmentedChoice(
                listOf(false to Res.string.feature_overview_rarity_casual, true to Res.string.feature_overview_rarity_collector),
                collector,
                onCollector,
            )
        }
        IconButton(onClick = { info = true }) {
            Icon(Icons.Outlined.Info, contentDescription = stringResource(Res.string.feature_overview_rarity_info_title))
        }
    }
    Spacer(Modifier.height(12.dp))
    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
        groups.forEach { group ->
            val rarity = Rarity.valueOf(group.key)
            val color = rarity.color(MaterialTheme.colorScheme.outline)
            val name = stringResource(rarity.label())
            val percent = group.records.size * 100f / total
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable { onGroupClick(group, name) },
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(group.records.size.toFloat() / max).background(color.copy(alpha = 0.28f)))
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(color))
                    Spacer(Modifier.width(10.dp))
                    Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(number.format(group.records.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
                    Text(
                        if (percent < 1f) stringResource(Res.string.feature_overview_rarity_under_one) else "${percent.roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(44.dp).padding(start = 8.dp),
                    )
                }
            }
        }
    }
    if (info) {
        AlertDialog(
            onDismissRequest = { info = false },
            confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(Res.string.feature_overview_rarity_close)) } },
            title = { Text(stringResource(Res.string.feature_overview_rarity_info_title)) },
            text = {
                val casual = RarityScale.CASUAL_HAVE
                val ratio = RarityScale.COLLECTOR_RATIO
                Text(
                    if (mode == RarityMode.Casual) stringResource(
                        Res.string.feature_overview_rarity_info_casual,
                        casual[0], casual[1], casual[2], casual[3],
                    ) else stringResource(
                        Res.string.feature_overview_rarity_info_collector,
                        ratio[0].toString().replace('.', ','), ratio[1].toString().replace('.', ','), ratio[2].toString().replace('.', ','), ratio[3].toString().replace('.', ','),
                    ),
                )
            },
        )
    }
}
