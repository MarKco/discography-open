package com.ilsecondodasinistra.discography.feature.collection

import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_nationality_unknown
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_nationality_mixed
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_nationality_italian
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_nationality_foreign
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_format_ten
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_format_single
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_format_seven
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_format_other
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_format_multi
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_format_double
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_format_box
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filters
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_shops
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_review
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_purchase_kind
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_purchase
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_no_shop
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_no_price
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_mood
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_texts
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_with_lyrics
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_with_translations
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_nationality
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_live
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_genres
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_formats
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_folders
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_decades
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filter_artist_country
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_decade
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_clear_filters
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind_unknown
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind_purchased
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind_inherited
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind_gift
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.CollectionFilter
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.ui.SectionTitle
import com.ilsecondodasinistra.discography.core.ui.isoCountryLabel
import com.ilsecondodasinistra.discography.core.ui.label
import com.ilsecondodasinistra.discography.core.model.Mood

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterSheet(
    filter: CollectionFilter,
    options: FilterOptions,
    onDismiss: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onToggleGenre: (String) -> Unit,
    onToggleDecade: (Int) -> Unit,
    onToggleFormat: (FormatCategory) -> Unit,
    onToggleShop: (Long) -> Unit,
    onToggleKind: (PurchaseKind) -> Unit,
    onToggleNationality: (Nationality) -> Unit,
    onToggleLive: (LiveState) -> Unit,
    onToggleCountry: (String) -> Unit,
    onToggleReview: () -> Unit,
    onToggleNoPrice: () -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleTranslations: () -> Unit,
    onToggleMood: (Mood) -> Unit,
    onClear: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.feature_collection_filters),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClear, enabled = filter.activeCount > 0) {
                    Text(stringResource(Res.string.feature_collection_clear_filters))
                }
            }
            ChipGroup(stringResource(Res.string.feature_collection_filter_formats), options.formats, filter.formats, { it.label() }, onToggleFormat)
            ChipGroup(
                stringResource(Res.string.feature_collection_filter_decades), options.decades, filter.decades,
                { stringResource(Res.string.feature_collection_decade, (it % 100).toString().padStart(2, '0')) }, onToggleDecade,
            )
            SectionTitle(stringResource(Res.string.feature_collection_filter_texts), top = 16.dp)
            FlowRow(modifier = Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(filter.withLyrics, onToggleLyrics, { Text(stringResource(Res.string.feature_collection_filter_with_lyrics)) })
                FilterChip(filter.withTranslations, onToggleTranslations, { Text(stringResource(Res.string.feature_collection_filter_with_translations)) })
            }
            ChipGroup(stringResource(Res.string.feature_collection_filter_mood), Mood.entries, filter.moods, { it.label() }, onToggleMood)
            ChipGroup(
                stringResource(Res.string.feature_collection_filter_nationality), options.nationalities, filter.nationalities,
                { it.label() }, onToggleNationality,
            )
            ChipGroup(stringResource(Res.string.feature_collection_filter_live), listOf(LiveState.Live, LiveState.Partial, LiveState.None), filter.live, { it.label() }, onToggleLive)
            ChipGroup(
                stringResource(Res.string.feature_collection_filter_artist_country), options.countries, filter.artistCountries,
                { isoCountryLabel(it) }, onToggleCountry,
            )
            ChipGroup(stringResource(Res.string.feature_collection_filter_genres), options.genres, filter.genres, { it }, onToggleGenre)
            ChipGroup(stringResource(Res.string.feature_collection_filter_folders), options.folders, filter.folders, { it }, onToggleFolder)
            val shopNames = options.shops.associate { it.shop.id to "${it.shop.name} (${it.copies})" }
            ChipGroup(
                stringResource(Res.string.feature_collection_filter_shops),
                if (options.shops.isEmpty()) emptyList() else listOf(CollectionFilter.NO_SHOP) + options.shops.map { it.shop.id },
                filter.shops,
                { if (it == CollectionFilter.NO_SHOP) stringResource(Res.string.feature_collection_filter_no_shop) else shopNames[it].orEmpty() },
                onToggleShop,
            )
            ChipGroup(
                stringResource(Res.string.feature_collection_filter_purchase_kind), PurchaseKind.entries, filter.purchaseKinds,
                { it.label() }, onToggleKind,
            )
            SectionTitle(stringResource(Res.string.feature_collection_filter_purchase), top = 16.dp)
            FlowRow(modifier = Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(filter.toReview, onToggleReview, { Text(stringResource(Res.string.feature_collection_filter_review)) })
                FilterChip(filter.withoutPrice, onToggleNoPrice, { Text(stringResource(Res.string.feature_collection_filter_no_price)) })
            }
        }
    }
}

@Composable
private fun <T> ChipGroup(
    title: String,
    values: List<T>,
    selected: Set<T>,
    label: @Composable (T) -> String,
    onToggle: (T) -> Unit,
) {
    if (values.isEmpty()) return
    SectionTitle(title, top = 16.dp)
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        values.forEach { value ->
            FilterChip(
                selected = value in selected,
                onClick = { onToggle(value) },
                label = { Text(label(value)) },
            )
        }
    }
}

@Composable
private fun Nationality.label(): String = stringResource(
    when (this) {
        Nationality.Italian -> Res.string.feature_collection_nationality_italian
        Nationality.Foreign -> Res.string.feature_collection_nationality_foreign
        Nationality.Mixed -> Res.string.feature_collection_nationality_mixed
        Nationality.Unknown -> Res.string.feature_collection_nationality_unknown
    },
)

@Composable
private fun PurchaseKind.label(): String = stringResource(
    when (this) {
        PurchaseKind.Purchased -> CoreUiRes.string.core_ui_purchase_kind_purchased
        PurchaseKind.Gift -> CoreUiRes.string.core_ui_purchase_kind_gift
        PurchaseKind.Inherited -> CoreUiRes.string.core_ui_purchase_kind_inherited
        PurchaseKind.Unknown -> CoreUiRes.string.core_ui_purchase_kind_unknown
    },
)

@Composable
internal fun FormatCategory.label(): String = stringResource(
    when (this) {
        FormatCategory.SingleLp -> Res.string.feature_collection_format_single
        FormatCategory.DoubleLp -> Res.string.feature_collection_format_double
        FormatCategory.MultiLp -> Res.string.feature_collection_format_multi
        FormatCategory.BoxSet -> Res.string.feature_collection_format_box
        FormatCategory.TenInch -> Res.string.feature_collection_format_ten
        FormatCategory.SevenInch -> Res.string.feature_collection_format_seven
        FormatCategory.Other -> Res.string.feature_collection_format_other
    },
)
