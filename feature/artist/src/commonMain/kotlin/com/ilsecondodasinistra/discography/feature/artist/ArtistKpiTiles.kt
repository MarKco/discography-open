package com.ilsecondodasinistra.discography.feature.artist

import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_value
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_top_record
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_spent
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_share
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_records
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_oldest
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_newest
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_listens
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_last
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_hours
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_first
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_kpi_credit_listens
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_summary
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.ArtistKpi
import com.ilsecondodasinistra.discography.core.model.formatEuro
import com.ilsecondodasinistra.discography.core.ui.CollapsibleSection
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.StatTileGrid
import com.ilsecondodasinistra.discography.core.ui.TileData
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

/** The summary tiles of the artist page, as chosen in the tiles settings (the gear sits on the title). */
@Composable
internal fun ArtistKpiSection(state: ArtistUiState, onKpiSettings: () -> Unit) {
    if (state.loading) return
    CollapsibleSection("artist.kpis", stringResource(CoreUiRes.string.core_ui_summary), onKpiSettings, titlePadding = 20.dp) {
        StatTileGrid(LocalNowPlaying.current.artistKpis.visible.map { it.tile(state) }, horizontalPadding = 0.dp)
    }
}

@Composable
private fun ArtistKpi.tile(state: ArtistUiState): TileData {
    val main = state.asMainArtist
    val listening = state.listening
    val records = (main + state.inCredits).distinctBy { it.record.key }.size
    val years = main.mapNotNull { it.record.originalYear ?: it.record.year }
    @Composable fun label(id: StringResource) = stringResource(id)
    fun date(millis: Long?) = millis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(dayMonthYear) } ?: "—"
    return when (this) {
        ArtistKpi.Records -> TileData(label(Res.string.feature_artist_kpi_records), "$records")
        ArtistKpi.Listens -> TileData(label(Res.string.feature_artist_kpi_listens), listenCountText(listening.listens.sumOf { it.weight.toDouble() }.toFloat()))
        ArtistKpi.Hours -> TileData(label(Res.string.feature_artist_kpi_hours), formatHours(listening.hours))
        ArtistKpi.CollectionShare -> TileData(
            label(Res.string.feature_artist_kpi_share),
            if (state.collectionSize == 0) "—" else "${(records * 100f / state.collectionSize).let { if (it in 0.01f..1f) 1 else it.toInt() }}%",
        )
        ArtistKpi.LastListen -> TileData(label(Res.string.feature_artist_kpi_last), date(listening.listens.maxOfOrNull { it.startedAt }))
        ArtistKpi.FirstListen -> TileData(label(Res.string.feature_artist_kpi_first), date(listening.listens.minOfOrNull { it.startedAt }))
        ArtistKpi.TopRecord -> TileData(
            label(Res.string.feature_artist_kpi_top_record),
            listening.top.firstOrNull()?.let { listenCountText(it.second) } ?: "—",
            listening.top.firstOrNull()?.first?.title,
        )
        ArtistKpi.DiscogsValue -> TileData(label(Res.string.feature_artist_kpi_value), state.valueCents?.let(::formatEuro) ?: "—")
        ArtistKpi.Spent -> TileData(label(Res.string.feature_artist_kpi_spent), state.spentCents?.let(::formatEuro) ?: "—")
        ArtistKpi.OldestYear -> TileData(label(Res.string.feature_artist_kpi_oldest), years.minOrNull()?.toString() ?: "—")
        ArtistKpi.NewestYear -> TileData(label(Res.string.feature_artist_kpi_newest), years.maxOrNull()?.toString() ?: "—")
        ArtistKpi.CreditListens -> TileData(label(Res.string.feature_artist_kpi_credit_listens), listenCountText(listening.inCredits))
    }
}
