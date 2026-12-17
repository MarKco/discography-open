package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class KpiLayoutTest {
    @Test
    fun nothingSavedShowsTheOldTiles() {
        val layout = decodeSpendingKpis(null)
        assertEquals(SpendingKpi.entries, layout.order)
        assertEquals(
            listOf(SpendingKpi.Spent, SpendingKpi.Purchases, SpendingKpi.Average, SpendingKpi.CollectionValue),
            layout.visible,
        )
        assertEquals(KpiLayout.default(SpendingKpi.entries), layout)
        assertEquals(8, decodeOverviewKpis("").visible.size)
        assertEquals(4, decodeListeningKpis(null).visible.size)
        assertEquals(4, decodeArtistKpis(null).visible.size)
    }

    @Test
    fun orderAndHiddenRoundTrip() {
        val layout = decodeListeningKpis(null)
            .moved(ListeningKpi.entries.reversed())
            .toggled(ListeningKpi.Listens)
            .toggled(ListeningKpi.TopRecord)
        assertEquals(layout, decodeListeningKpis(layout.encode()))
        assertEquals(false, ListeningKpi.Listens in layout.visible)
        assertEquals(true, ListeningKpi.TopRecord in layout.visible)
    }

    @Test
    fun unknownAndRepeatedNamesAreIgnored() {
        val layout = decodeArtistKpis("Nope,Hours,-Hours,Records")
        assertEquals(ArtistKpi.Hours, layout.order[0])
        assertEquals(ArtistKpi.Records, layout.order[1])
        assertEquals(ArtistKpi.entries.size, layout.order.size)
        assertEquals(true, ArtistKpi.Hours in layout.visible)
    }

    @Test
    fun tilesAddedByAnUpdateAreAppendedWithTheirDefault() {
        val layout = decodeOverviewKpis("Tracks,-Records")
        assertEquals(listOf(OverviewKpi.Tracks, OverviewKpi.Records), layout.order.take(2))
        assertEquals(false, OverviewKpi.Records in layout.visible)
        assertEquals(true, OverviewKpi.Artists in layout.visible)
        assertEquals(false, OverviewKpi.Longest in layout.visible)
    }
}
