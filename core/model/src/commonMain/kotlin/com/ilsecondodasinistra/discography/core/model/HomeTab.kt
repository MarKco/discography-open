package com.ilsecondodasinistra.discography.core.model

/** The tabs of the home bottom bar, in their default order. */
enum class HomeTab { Collection, Random, Stats, Spending, Overview, Statistics }

/** A saved tab order made whole: unknown names dropped, repeats ignored, tabs it doesn't mention appended in the default order. */
fun normalizeTabOrder(names: List<String>): List<HomeTab> {
    val known = names.mapNotNull { name -> HomeTab.entries.firstOrNull { it.name == name } }.distinct()
    return known + HomeTab.entries.filter { it !in known }
}

/** Preferences and backups store the order as comma separated names. */
fun List<HomeTab>.encodeTabOrder(): String = joinToString(",") { it.name }

fun decodeTabOrder(encoded: String?): List<HomeTab> = normalizeTabOrder(encoded.orEmpty().split(',').map { it.trim() })
