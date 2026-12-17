package com.ilsecondodasinistra.discography.feature.widget

import android.content.Context
import com.ilsecondodasinistra.discography.core.model.ForgottenRecord
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.formatListenWeight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** "3 giorni", "14 mesi", "2 anni". */
internal fun Context.elapsedText(from: LocalDate, today: LocalDate = LocalDate.now()): String {
    val days = ChronoUnit.DAYS.between(from, today).toInt()
    val months = ChronoUnit.MONTHS.between(from, today).toInt()
    val years = ChronoUnit.YEARS.between(from, today).toInt()
    return when {
        months < 1 -> resources.getQuantityString(R.plurals.widget_days, days, days)
        years < 2 -> resources.getQuantityString(R.plurals.widget_months, months, months)
        else -> resources.getQuantityString(R.plurals.widget_years, years, years)
    }
}

internal fun Context.forgottenLine(item: ForgottenRecord): String = item.lastListen
    ?.let { getString(R.string.widget_last_listen, elapsedText(it)) }
    ?: getString(R.string.widget_never_listened)

/** "1 ascolto", "3½ ascolti". */
internal fun Context.listensText(value: Float): String =
    getString(if (value > 0f && value <= 1f) R.string.widget_listens_one else R.string.widget_listens_many, formatListenWeight(value))

internal fun Context.decadeText(decade: Int): String =
    if (decade >= 2000) getString(R.string.widget_decade_2000, decade) else getString(R.string.widget_decade, decade % 100)
