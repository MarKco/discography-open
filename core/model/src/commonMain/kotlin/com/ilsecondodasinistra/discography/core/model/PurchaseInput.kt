package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate

/**
 * What the purchase form holds while the user types: texts, validated here so that every place with the form
 * (the edit sheet, adding a release from Discogs) agrees on what is an error. [month] is 0 for "no month".
 */
data class PurchaseInput(
    val kind: PurchaseKind = PurchaseKind.Purchased,
    val shop: String = "",
    val year: String = "",
    val month: Int = 0,
    val day: String = "",
    val price: String = "",
) {
    /** The date as precisely as it was entered; null when there is none or it is not valid. */
    val date: PartialDate?
        get() = year.trim().toIntOrNull()?.let { y ->
            runCatching { PartialDate(y, month.takeIf { it > 0 }, day.trim().toIntOrNull().takeIf { month > 0 }) }.getOrNull()
        }

    /** A month or a day without a year, a year or a day that isn't a number, a day that doesn't exist, a day without a month. */
    val dateError: Boolean
        get() = when {
            year.isBlank() -> month > 0 || day.isNotBlank()
            date == null -> true
            day.isNotBlank() && day.trim().toIntOrNull() == null -> true
            else -> month == 0 && day.isNotBlank()
        }

    val priceCents: Int? get() = parseEuroCents(price)

    /** Only a purchase has a price, and it must be an amount when written. */
    val priceError: Boolean get() = kind == PurchaseKind.Purchased && price.isNotBlank() && priceCents == null

    val isValid: Boolean get() = !dateError && !priceError

    /** Nothing was filled in: the default "Acquistato" with no detail says nothing about the copy. */
    val isUntouched: Boolean
        get() = kind == PurchaseKind.Purchased && shop.isBlank() && year.isBlank() && month == 0 && day.isBlank() && price.isBlank()

    fun toEdit() = PurchaseEdit(
        kind = kind,
        shopName = shop.trim().ifEmpty { null },
        date = date,
        priceCents = priceCents.takeIf { kind == PurchaseKind.Purchased },
    )

    fun withToday(today: LocalDate = LocalDate.now()) = copy(year = today.year.toString(), month = today.monthValue, day = today.dayOfMonth.toString())

    companion object {
        fun from(current: Purchase?) = PurchaseInput(
            kind = current?.kind ?: PurchaseKind.Purchased,
            shop = current?.shop?.name.orEmpty(),
            year = current?.date?.year?.toString().orEmpty(),
            month = current?.date?.month ?: 0,
            day = current?.date?.day?.toString().orEmpty(),
            price = current?.priceCents?.let { "%d,%02d".format(it / 100, it % 100) }.orEmpty(),
        )
    }
}
