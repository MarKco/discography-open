package com.ilsecondodasinistra.discography.core.data

/** Progress of a refresh of the Discogs prices: [done] of [total] releases. */
data class MarketRefresh(val running: Boolean = false, val done: Int = 0, val total: Int = 0)
