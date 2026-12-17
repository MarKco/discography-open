package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_year
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_today
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_shop
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_price_hint
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_price_error
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_month_none
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_month
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind_unknown
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind_purchased
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind_inherited
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_kind_gift
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_day
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_date_error
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.PurchaseInput
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.ShopWithCount
import kotlinx.coroutines.flow.collectLatest
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private val months = Month.entries.map { it.getDisplayName(TextStyle.FULL, Locale.ITALIAN) }

/** Keeps the form across a rotation or a process restart. */
val PurchaseInputSaver = listSaver<PurchaseInput, Any>(
    save = { listOf(it.kind.name, it.shop, it.year, it.month, it.day, it.price) },
    restore = {
        PurchaseInput(
            kind = PurchaseKind.valueOf(it[0] as String),
            shop = it[1] as String,
            year = it[2] as String,
            month = it[3] as Int,
            day = it[4] as String,
            price = it[5] as String,
        )
    },
)

@Composable
internal fun PurchaseKind.label() = stringResource(
    when (this) {
        PurchaseKind.Purchased -> Res.string.core_ui_purchase_kind_purchased
        PurchaseKind.Gift -> Res.string.core_ui_purchase_kind_gift
        PurchaseKind.Inherited -> Res.string.core_ui_purchase_kind_inherited
        PurchaseKind.Unknown -> Res.string.core_ui_purchase_kind_unknown
    },
)

/**
 * While something inside has focus, scrolls the enclosing scroll container so the whole element (plus a small margin)
 * stays above the keyboard: repeated while the keyboard animates in and when the element changes size, e.g. the shop
 * suggestions shrinking as the user types. The container must be shrunk by the keyboard (`imePadding` before its scroll).
 */
@Composable
private fun Modifier.keepAboveKeyboard(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val margin = with(density) { 16.dp.toPx() }
    val ime = WindowInsets.ime
    LaunchedEffect(focused, size) {
        if (!focused || size == IntSize.Zero) return@LaunchedEffect
        snapshotFlow { ime.getBottom(density) }.collectLatest {
            requester.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + margin))
        }
    }
    return this
        .onSizeChanged { size = it }
        .onFocusChanged { focused = it.hasFocus }
        .bringIntoViewRequester(requester)
}

/**
 * The fields of a purchase: kind, shop (with the existing shops as suggestions), date (year / month / day, as
 * precise as it is known, or "Oggi") and price (only for a purchase). Shared by the edit sheet and by
 * adding a release from Discogs; errors come from [PurchaseInput].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PurchaseFormFields(input: PurchaseInput, onChange: (PurchaseInput) -> Unit, shops: List<ShopWithCount>) {
    var monthMenu by remember { mutableStateOf(false) }
    val suggestions = shops.map { it.shop.name }
        .filter { input.shop.isBlank() || (it.contains(input.shop, ignoreCase = true) && !it.equals(input.shop, ignoreCase = true)) }
        .take(8)
    val yearFocus = remember { FocusRequester() }
    val dayFocus = remember { FocusRequester() }
    val priceFocus = remember { FocusRequester() }
    val hasPrice = input.kind == PurchaseKind.Purchased
    // Next skips the month menu (a button) and whatever is disabled or hidden.
    val afterYear = if (input.month > 0) dayFocus else if (hasPrice) priceFocus else null
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PurchaseKind.entries.forEach { option ->
                FilterChip(selected = input.kind == option, onClick = { onChange(input.copy(kind = option)) }, label = { Text(option.label()) })
            }
        }
        Column(Modifier.keepAboveKeyboard(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.shop,
                onValueChange = { onChange(input.copy(shop = it)) },
                label = { Text(stringResource(Res.string.core_ui_purchase_shop)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { yearFocus.requestFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
            if (suggestions.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { name -> SuggestionChip(onClick = { onChange(input.copy(shop = name)) }, label = { Text(name) }) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            OutlinedTextField(
                value = input.year,
                onValueChange = { onChange(input.copy(year = it.filter(Char::isDigit).take(4))) },
                label = { Text(stringResource(Res.string.core_ui_purchase_year)) },
                singleLine = true,
                isError = input.dateError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = if (afterYear != null) ImeAction.Next else ImeAction.Done),
                keyboardActions = KeyboardActions(onNext = { afterYear?.requestFocus() }),
                modifier = Modifier.weight(1f).focusRequester(yearFocus).keepAboveKeyboard(),
            )
            // The month is a field like the other two (same height, border and label), read only: a tap opens the list.
            Box(Modifier.weight(1.6f)) {
                OutlinedTextField(
                    value = if (input.month == 0) "" else months[input.month - 1],
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(Res.string.core_ui_purchase_month)) },
                    trailingIcon = { Icon(Icons.Rounded.ExpandMore, contentDescription = null) },
                    singleLine = true,
                    isError = input.dateError,
                    modifier = Modifier.fillMaxWidth(),
                )
                // The text field would take the touch itself (to place a cursor): a transparent layer on top opens the menu.
                Box(Modifier.matchParentSize().clickable(role = Role.DropdownList) { monthMenu = true })
                DropdownMenu(expanded = monthMenu, onDismissRequest = { monthMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.core_ui_purchase_month_none)) },
                        onClick = { onChange(input.copy(month = 0, day = "")); monthMenu = false },
                    )
                    months.forEachIndexed { index, name ->
                        DropdownMenuItem(text = { Text(name) }, onClick = { onChange(input.copy(month = index + 1)); monthMenu = false })
                    }
                }
            }
            OutlinedTextField(
                value = input.day,
                onValueChange = { onChange(input.copy(day = it.filter(Char::isDigit).take(2))) },
                label = { Text(stringResource(Res.string.core_ui_purchase_day)) },
                singleLine = true,
                enabled = input.month > 0,
                isError = input.dateError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = if (hasPrice) ImeAction.Next else ImeAction.Done),
                keyboardActions = KeyboardActions(onNext = { priceFocus.requestFocus() }),
                modifier = Modifier.weight(0.9f).focusRequester(dayFocus).keepAboveKeyboard(),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (input.dateError) {
                Text(
                    stringResource(Res.string.core_ui_purchase_date_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(Modifier.weight(1f)) {}
            }
            TextButton(onClick = { onChange(input.withToday()) }) { Text(stringResource(Res.string.core_ui_purchase_today)) }
        }
        if (hasPrice) {
            OutlinedTextField(
                value = input.price,
                onValueChange = { onChange(input.copy(price = it)) },
                label = { Text(stringResource(Res.string.core_ui_purchase_price_hint)) },
                singleLine = true,
                isError = input.priceError,
                supportingText = if (input.priceError) ({ Text(stringResource(Res.string.core_ui_purchase_price_error)) }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth().focusRequester(priceFocus).keepAboveKeyboard(),
            )
        }
    }
}
