package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.model.Shop

/** What renaming a shop means: a plain rename, or a merge into the shop that already has that name. */
internal sealed interface ShopRename {
    data object Invalid : ShopRename
    data object Unchanged : ShopRename
    data class Rename(val name: String) : ShopRename
    data class Merge(val into: Shop) : ShopRename
}

internal fun cleanShopName(name: String): String = name.trim().replace(SPACES, " ")

/** Names are unique ignoring case: giving a shop the name of another one merges them. */
internal fun planShopRename(shops: List<Shop>, id: Long, newName: String): ShopRename {
    val name = cleanShopName(newName)
    if (name.isEmpty()) return ShopRename.Invalid
    val current = shops.firstOrNull { it.id == id } ?: return ShopRename.Invalid
    shops.firstOrNull { it.id != id && it.name.equals(name, ignoreCase = true) }?.let { return ShopRename.Merge(it) }
    return if (current.name == name) ShopRename.Unchanged else ShopRename.Rename(name)
}

private val SPACES = Regex("""\s+""")
