package com.ilsecondodasinistra.discography.core.model

/** A tile of a screen's summary row; [defaultVisible] ones are what the screen showed before the tiles became configurable. */
interface KpiId {
    val defaultVisible: Boolean
}

/** Tiles of "Schei". The first four are the default ones. */
enum class SpendingKpi(override val defaultVisible: Boolean = false) : KpiId {
    Spent(true), Purchases(true), Average(true), CollectionValue(true),
    Profit, Gifts, Inherited, Free, MostPaid, LeastPaid, BestBargain, ToReview, NoPrice, Shops, SpentThisYear, SpentThisMonth,
}

/** Tiles of "Collezione". The first seven are the default ones. */
enum class OverviewKpi(override val defaultVisible: Boolean = false) : KpiId {
    Records(true), Artists(true), TotalMusic(true), AverageDuration(true), Labels(true), Tracks(true), AverageAge(true),
    Longest, Shortest, Oldest, Newest, NeverListened, DaysToFinish, AverageValue, Genres, Countries, TopDecade, TopArtist, AddedThisYear,
    Weight(true),
}

/** Tiles of "Ascolti". The first four are the default ones. */
enum class ListeningKpi(override val defaultVisible: Boolean = false) : KpiId {
    Listens(true), Hours(true), DistinctRecords(true), Streak(true),
    AveragePerDay, TopRecord, TopArtist, TopDecade, NeverListened, BestStreak, ListensToday, ListensThisWeek,
}

/** Tiles of the artist page. The first four are the default ones. */
enum class ArtistKpi(override val defaultVisible: Boolean = false) : KpiId {
    Records(true), Listens(true), Hours(true), CollectionShare(true),
    LastListen, FirstListen, TopRecord, DiscogsValue, Spent, OldestYear, NewestYear, CreditListens,
}

/** Which screen a tile row belongs to (the settings page opens on the section of the screen the gear was tapped on). */
enum class KpiScreen { Spending, Overview, Listening, Artist }

/** The tiles of one screen: every one of them in the user's [order], the ones in [hidden] not shown. */
data class KpiLayout<E>(val order: List<E>, val hidden: Set<E>) where E : Enum<E>, E : KpiId {
    val visible: List<E> get() = order.filter { it !in hidden }

    fun toggled(kpi: E): KpiLayout<E> = copy(hidden = if (kpi in hidden) hidden - kpi else hidden + kpi)

    fun moved(order: List<E>): KpiLayout<E> = copy(order = order)

    /** Preferences and backups store the layout as comma separated names, a hidden one prefixed with `-`. */
    fun encode(): String = order.joinToString(",") { if (it in hidden) "-${it.name}" else it.name }

    companion object {
        fun <E> default(entries: List<E>): KpiLayout<E> where E : Enum<E>, E : KpiId =
            KpiLayout(entries, entries.filterNot { it.defaultVisible }.toSet())

        /**
         * A saved layout made whole: unknown names dropped, repeats ignored, tiles it doesn't mention (added by an
         * update) appended in the default order, shown or hidden as their default says.
         */
        fun <E> decode(encoded: String?, entries: List<E>): KpiLayout<E> where E : Enum<E>, E : KpiId {
            val seen = LinkedHashMap<E, Boolean>()
            for (raw in encoded.orEmpty().split(',')) {
                val name = raw.trim()
                val isHidden = name.startsWith("-")
                val kpi = entries.firstOrNull { it.name == name.removePrefix("-") } ?: continue
                seen.putIfAbsent(kpi, isHidden)
            }
            val missing = entries.filter { it !in seen }
            val hidden = seen.filterValues { it }.keys + missing.filterNot { it.defaultVisible }
            return KpiLayout(seen.keys.toList() + missing, hidden)
        }
    }
}

fun decodeSpendingKpis(encoded: String?) = KpiLayout.decode(encoded, SpendingKpi.entries)
fun decodeOverviewKpis(encoded: String?) = KpiLayout.decode(encoded, OverviewKpi.entries)
fun decodeListeningKpis(encoded: String?) = KpiLayout.decode(encoded, ListeningKpi.entries)
fun decodeArtistKpis(encoded: String?) = KpiLayout.decode(encoded, ArtistKpi.entries)
