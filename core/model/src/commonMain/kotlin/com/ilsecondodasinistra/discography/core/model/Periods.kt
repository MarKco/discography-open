package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate

/** First day of "the last 12 months" up to [today] included: 365 (or 366) days, the same in Ascolti and Schei. */
fun lastTwelveMonthsStart(today: LocalDate): LocalDate = today.minusMonths(12).plusDays(1)
