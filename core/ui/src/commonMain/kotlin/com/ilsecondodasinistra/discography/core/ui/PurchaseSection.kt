package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_save
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_shop
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_reviewed
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_review
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_price_unknown
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_price
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_none
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_flag_uncertain_shop
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_flag_shipping
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_flag_multiple_prices
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_flag_multiple_copies
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_flag_foreign_currency
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_flag_discount
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_flag_bundle
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_flag_approximate
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_edit_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_edit
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_date
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_clear_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_clear_message
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_clear
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_add
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_value_condition
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_value
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_updated
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_saved_lowest
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_saved
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_overpaid_lowest
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_overpaid
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_lowest
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_market_even
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_cancel
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.MarketSnapshot
import com.ilsecondodasinistra.discography.core.model.MarketSource
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.PurchaseInput
import com.ilsecondodasinistra.discography.core.model.Purchase
import com.ilsecondodasinistra.discography.core.model.PurchaseEdit
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.ReviewFlag
import com.ilsecondodasinistra.discography.core.model.ShopWithCount
import com.ilsecondodasinistra.discography.core.model.comparePrice
import com.ilsecondodasinistra.discography.core.model.valueFor
import com.ilsecondodasinistra.discography.core.model.format
import com.ilsecondodasinistra.discography.core.model.formatEuro
import kotlinx.coroutines.flow.map

@Composable
private fun ReviewFlag.label() = stringResource(
    when (this) {
        ReviewFlag.ApproximatePrice -> Res.string.core_ui_purchase_flag_approximate
        ReviewFlag.MultiplePrices -> Res.string.core_ui_purchase_flag_multiple_prices
        ReviewFlag.ForeignCurrency -> Res.string.core_ui_purchase_flag_foreign_currency
        ReviewFlag.Discount -> Res.string.core_ui_purchase_flag_discount
        ReviewFlag.Shipping -> Res.string.core_ui_purchase_flag_shipping
        ReviewFlag.Bundle -> Res.string.core_ui_purchase_flag_bundle
        ReviewFlag.MultipleCopies -> Res.string.core_ui_purchase_flag_multiple_copies
        ReviewFlag.UncertainShop -> Res.string.core_ui_purchase_flag_uncertain_shop
    },
)

/** The "Acquisto" card of the record detail: where, when and for how much; edit in a sheet. */
@Composable
internal fun PurchaseCard(record: RecordSummary, mediaCondition: String?, colors: CoverColors) {
    val actions = LocalPurchaseActions.current
    // Null until the first emission: "no purchase" must not be shown, nor edited, before it is known.
    val loaded by remember(actions, record.key) { actions.purchase(record.key).map { LoadedPurchase(it) } }.collectAsState(initial = null)
    val purchase = loaded?.purchase
    val shops by remember(actions) { actions.shops }.collectAsState(initial = emptyList())
    val market by remember(actions, record.releaseId) { actions.market(record.releaseId) }.collectAsState(initial = null)
    var editing by rememberSaveable { mutableStateOf(false) }

    CollapsibleCard(
        id = "detail.purchase",
        title = stringResource(Res.string.core_ui_purchase_title),
        titleColor = colors.accent,
        trailing = {
            IconButton(onClick = { editing = true }, enabled = loaded != null) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.core_ui_purchase_edit))
            }
        },
    ) {
        run {
            val p = purchase
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (loaded == null) {
                    Unit
                } else if (p == null) {
                    Text(
                        stringResource(Res.string.core_ui_purchase_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { editing = true }) {
                        Text(stringResource(Res.string.core_ui_purchase_add), color = colors.accent)
                    }
                } else {
                    InfoRow(stringResource(Res.string.core_ui_purchase_kind), p.kind.label())
                    p.shop?.let { InfoRow(stringResource(Res.string.core_ui_purchase_shop), it.name) }
                    p.date?.let { InfoRow(stringResource(Res.string.core_ui_purchase_date), it.format()) }
                    if (p.kind == PurchaseKind.Purchased) {
                        InfoRow(
                            stringResource(Res.string.core_ui_purchase_price),
                            p.priceCents?.let(::formatEuro) ?: stringResource(Res.string.core_ui_purchase_price_unknown),
                        )
                    }
                    if (p.needsReview) {
                        val reasons = p.review.map { it.label() }.joinToString(", ")
                        Text(
                            stringResource(Res.string.core_ui_purchase_review, reasons),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = { actions.markReviewed(record.key) }) {
                            Text(stringResource(Res.string.core_ui_purchase_reviewed), color = colors.accent)
                        }
                    }
                }
                market?.let { MarketRows(it, mediaCondition, purchase, colors) }
            }
        }
    }
    val current = loaded
    if (editing && current != null) {
        PurchaseEditSheet(
            current = current.purchase,
            shops = shops,
            onDismiss = { editing = false },
            onSave = { edit ->
                actions.save(record, edit)
                editing = false
            },
        )
    }
}

/** What Discogs says the copy is worth and, for a purchase with a price, how good the deal was. */
@Composable
private fun MarketRows(snapshot: MarketSnapshot, mediaCondition: String?, purchase: Purchase?, colors: CoverColors) {
    val value = snapshot.valueFor(MediaCondition.fromDiscogs(mediaCondition)) ?: return
    val label = stringResource(
        if (value.source == MarketSource.Suggested) Res.string.core_ui_market_value else Res.string.core_ui_market_lowest,
    )
    InfoRow(
        label,
        value.condition?.let { stringResource(Res.string.core_ui_market_value_condition, formatEuro(value.cents), it.code) } ?: formatEuro(value.cents),
    )
    Text(
        stringResource(Res.string.core_ui_market_updated, PartialDate.of(value.takenAt).format()),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val paid = purchase?.takeIf { it.kind == PurchaseKind.Purchased }?.priceCents ?: return
    val comparison = comparePrice(paid, value.cents) ?: return
    // The percentage is against the market value: say which one ("valore Discogs" or, without a suggestion, the lowest price).
    val suggested = value.source == MarketSource.Suggested
    when {
        comparison.isBargain -> Text(
            stringResource(
                if (suggested) Res.string.core_ui_market_saved else Res.string.core_ui_market_saved_lowest,
                formatEuro(comparison.savedCents), comparison.percent,
            ),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            color = colors.accent,
        )
        comparison.isRipOff && LocalNowPlaying.current.hideRipOffs -> Unit
        comparison.isRipOff -> Text(
            stringResource(
                if (suggested) Res.string.core_ui_market_overpaid else Res.string.core_ui_market_overpaid_lowest,
                formatEuro(-comparison.savedCents), -comparison.percent,
            ),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            color = MaterialTheme.colorScheme.error,
        )
        else -> Text(stringResource(Res.string.core_ui_market_even), style = MaterialTheme.typography.bodyMedium)
    }
}

/** The edit sheet of a copy's purchase, for screens that don't show the Acquisto card (the long-press menu of the list). */
@Composable
fun EditPurchaseSheet(record: RecordSummary, onDismiss: () -> Unit) {
    val actions = LocalPurchaseActions.current
    // Wait for the first emission: the sheet takes its starting values once.
    val loaded by remember(actions, record.key) { actions.purchase(record.key).map { LoadedPurchase(it) } }.collectAsState(initial = null)
    val shops by remember(actions) { actions.shops }.collectAsState(initial = emptyList())
    loaded?.let { current ->
        PurchaseEditSheet(
            current = current.purchase,
            shops = shops,
            onDismiss = onDismiss,
            onSave = { edit ->
                actions.save(record, edit)
                onDismiss()
            },
        )
    }
}

private class LoadedPurchase(val purchase: Purchase?)

/** Edits kind, shop, date (year / month / day, as precise as it is known) and price of a copy. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PurchaseEditSheet(
    current: Purchase?,
    shops: List<ShopWithCount>,
    onDismiss: () -> Unit,
    onSave: (PurchaseEdit) -> Unit,
) {
    var input by rememberSaveable(stateSaver = PurchaseInputSaver) { mutableStateOf(PurchaseInput.from(current)) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(Res.string.core_ui_purchase_edit_title), style = MaterialTheme.typography.titleLarge)
            PurchaseFormFields(input, { input = it }, shops)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (current != null) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text(stringResource(Res.string.core_ui_purchase_clear), color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(enabled = input.isValid, onClick = { onSave(input.toEdit()) }) { Text(stringResource(Res.string.core_ui_save)) }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(Res.string.core_ui_purchase_clear_title)) },
            text = { Text(stringResource(Res.string.core_ui_purchase_clear_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onSave(PurchaseEdit(PurchaseKind.Unknown, null, null, null))
                }) { Text(stringResource(Res.string.core_ui_purchase_clear), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(Res.string.core_ui_cancel)) } },
        )
    }
}
